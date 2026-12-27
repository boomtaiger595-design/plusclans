package plusvibe.clans;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Pillagers, piglins and villagers with TACZ guns. The gun mod is used through reflection. */
public final class GunMobs {
    private static final Logger LOG = LoggerFactory.getLogger("PlusClans");

    /** Saved as config/plusclans-mobs.json */
    static class Config {
        double pillagerChance = 1.0;
        double piglinChance = 0.5;
        double villagerChance = 0.25;
        double range = 40;
        double spreadDegrees = 4;
        int fireDelayTicks = 10;
        int reloadTicks = 60;
        float dropChance = 0.05F;
        List<String> pillagerGuns = List.of("tacz:ak47", "tacz:m4a1", "tacz:hk_mp5a5", "tacz:m870", "tacz:ai_awp");
        List<String> piglinGuns = List.of("tacz:deagle", "tacz:uzi", "tacz:db_short");
        List<String> villagerGuns = List.of("tacz:glock_17", "tacz:m1911", "tacz:m4a1");
    }

    private static final class State {
        LivingEntity target;
        int wait = 20;
        boolean drawn;
        boolean reloading;
    }

    private static Config config = new Config();
    private static final List<Mob> PENDING = new ArrayList<>();
    private static final Map<Mob, State> ARMED = new HashMap<>();
    private static int ticks;
    private static boolean broken;

    private static Class<?> operator;
    private static Class<?> gunItem;

    private static String type(LivingEntity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
    }

    static void register() {
        if (!FabricLoader.getInstance().isModLoaded("tacz")) return;
        load();
        try {
            operator = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            gunItem = Class.forName("com.tacz.guns.api.item.IGun");
        } catch (ClassNotFoundException e) {
            LOG.error("Unsupported gun mod, armed mobs are off", e);
            return;
        }
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob) {
                String type = type(mob);
                if (type.equals("pillager") || type.equals("piglin") || type.equals("villager")) PENDING.add(mob);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PENDING.clear();
            ARMED.clear();
        });
    }

    private static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("plusclans-mobs.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path)) {
                Config read = gson.fromJson(Files.readString(path), Config.class);
                if (read != null) config = read;
            } else {
                Files.writeString(path, gson.toJson(config));
            }
        } catch (IOException | RuntimeException e) {
            LOG.error("Bad plusclans-mobs.json, using defaults", e);
        }
    }

    private static void tick() {
        if (broken) return;
        ticks++;
        try {
            for (Mob mob : new ArrayList<>(PENDING)) equip(mob);
            PENDING.clear();
            if (ticks % 2 != 0) return;
            ARMED.keySet().removeIf(mob -> mob.isRemoved() || !mob.isAlive());
            for (Map.Entry<Mob, State> entry : ARMED.entrySet()) act(entry.getKey(), entry.getValue());
        } catch (Exception e) {
            broken = true;
            LOG.error("Armed mobs stopped because of an error", e);
        }
    }

    private static void equip(Mob mob) throws ReflectiveOperationException {
        if (mob.isRemoved()) return;
        // the tag is saved with the mob, so each mob is rolled only once
        if (mob.addTag("plusclans_rolled") && !mob.isBaby()) {
            String type = type(mob);
            double chance = type.equals("pillager") ? config.pillagerChance
                    : type.equals("piglin") ? config.piglinChance : config.villagerChance;
            List<String> guns = type.equals("pillager") ? config.pillagerGuns
                    : type.equals("piglin") ? config.piglinGuns : config.villagerGuns;
            if (!guns.isEmpty() && mob.getRandom().nextDouble() < chance) {
                ItemStack gun = build(guns.get(mob.getRandom().nextInt(guns.size())));
                if (!gun.isEmpty()) {
                    mob.setItemSlot(EquipmentSlot.MAINHAND, gun);
                    mob.setDropChance(EquipmentSlot.MAINHAND, config.dropChance);
                }
            }
        }
        if (hasGun(mob)) ARMED.put(mob, new State());
    }

    private static boolean hasGun(Mob mob) {
        ItemStack held = mob.getMainHandItem();
        return !held.isEmpty() && gunItem.isInstance(held.getItem());
    }

    private static ItemStack build(String id) throws ReflectiveOperationException {
        Class<?> builderClass = Class.forName("com.tacz.guns.api.item.builder.GunItemBuilder");
        Class<?> fireMode = Class.forName("com.tacz.guns.api.item.gun.FireMode");
        Object builder = builderClass.getMethod("create").invoke(null);
        builderClass.getMethod("setId", Identifier.class).invoke(builder, Identifier.parse(id));
        builderClass.getMethod("setCount", int.class).invoke(builder, 1);
        builderClass.getMethod("setFireMode", fireMode).invoke(builder, fireMode.getField("SEMI").get(null));
        builderClass.getMethod("setAmmoCount", int.class).invoke(builder, 10);
        builderClass.getMethod("setAmmoInBarrel", boolean.class).invoke(builder, true);
        return (ItemStack) builderClass.getMethod("build").invoke(builder);
    }

    private static boolean validTarget(Mob mob, LivingEntity target) {
        if (target == null || !target.isAlive() || target.level() != mob.level()) return false;
        if (mob.distanceToSqr(target) > config.range * config.range) return false;
        if (target instanceof ServerPlayer player) {
            if (player.isCreative() || player.isSpectator()) return false;
            if (type(mob).equals("piglin")) {
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    if (BuiltInRegistries.ITEM.getKey(player.getItemBySlot(slot).getItem()).getPath().startsWith("golden_")) return false;
                }
            }
        }
        // claims protect from mobs
        if (Protection.inClaim(mob.level(), target.blockPosition())) return false;
        return mob.hasLineOfSight(target);
    }

    private static LivingEntity findTarget(Mob mob) {
        ServerLevel level = (ServerLevel) mob.level();
        List<LivingEntity> candidates = new ArrayList<>();
        if (type(mob).equals("villager")) {
            candidates.addAll(level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(config.range), e -> e instanceof Enemy));
        } else {
            candidates.addAll(level.players());
            if (type(mob).equals("pillager")) {
                candidates.addAll(level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(config.range), e -> type(e).equals("villager")));
            }
        }
        return candidates.stream().filter(e -> validTarget(mob, e))
                .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private static void act(Mob mob, State state) throws ReflectiveOperationException {
        if (!hasGun(mob)) return;
        if (ticks % 10 == 0 || (state.target != null && !state.target.isAlive())) state.target = findTarget(mob);
        state.wait = Math.max(0, state.wait - 2);
        LivingEntity target = state.target;
        if (target == null) return;

        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double dy = target.getY() + target.getBbHeight() * 0.6 - mob.getEyeY();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setXRot(pitch);

        // come closer if the target is far
        if (!type(mob).equals("villager") && mob.distanceToSqr(target) > 400) {
            mob.getNavigation().moveTo(target, 1.0);
        }

        if (state.wait > 0) return;
        if (!state.drawn) {
            Supplier<ItemStack> held = mob::getMainHandItem;
            operator.getMethod("draw", Supplier.class).invoke(mob, held);
            state.drawn = true;
            state.wait = 30;
            return;
        }
        if (state.reloading) {
            ItemStack gun = mob.getMainHandItem();
            Method ammo = gunItem.getMethod("setCurrentAmmoCount", ItemStack.class, int.class);
            ammo.invoke(gun.getItem(), gun, 10);
            gunItem.getMethod("setBulletInBarrel", ItemStack.class, boolean.class).invoke(gun.getItem(), gun, true);
            state.reloading = false;
        }

        float spread = (float) config.spreadDegrees;
        float shotYaw = yaw + (mob.getRandom().nextFloat() - 0.5F) * 2 * spread;
        float shotPitch = pitch + (mob.getRandom().nextFloat() - 0.5F) * 2 * spread;
        Supplier<Float> pitchSupplier = () -> shotPitch;
        Supplier<Float> yawSupplier = () -> shotYaw;
        Object result = operator.getMethod("shoot", Supplier.class, Supplier.class).invoke(mob, pitchSupplier, yawSupplier);

        switch (result.toString()) {
            case "SUCCESS" -> state.wait = config.fireDelayTicks;
            case "NEED_BOLT" -> {
                operator.getMethod("bolt").invoke(mob);
                state.wait = 20;
            }
            case "NO_AMMO" -> {
                state.reloading = true;
                state.wait = config.reloadTicks;
            }
            case "NOT_DRAW" -> state.drawn = false;
            default -> state.wait = 4;
        }
    }
}
