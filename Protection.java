package plusvibe.clans;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.lang.reflect.Proxy;

import plusvibe.clans.ClanData.Clan;

/** Claim = cube of 100 blocks in every direction around a clan block. */
public final class Protection {

    private static Clan claimAt(Level level, BlockPos pos, int extra) {
        if (!(level instanceof ServerLevel serverLevel)) return null;
        String dimension = level.dimension().identifier().toString();
        int r = Clans.RADIUS + extra;
        for (Clan clan : ClanData.get(serverLevel.getServer()).clans) {
            if (clan.dimension.equals(dimension)
                    && Math.abs(clan.pos.getX() - pos.getX()) <= r
                    && Math.abs(clan.pos.getY() - pos.getY()) <= r
                    && Math.abs(clan.pos.getZ() - pos.getZ()) <= r) {
                return clan;
            }
        }
        return null;
    }

    /** Projectiles and pets act for their owner. */
    private static Entity actor(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) return projectile.getOwner();
        if (entity instanceof OwnableEntity pet && pet.getOwner() != null) return pet.getOwner();
        return entity;
    }

    private static boolean isMember(Clan clan, Entity entity) {
        if (!(entity instanceof ServerPlayer)) return false;
        String uuid = entity.getStringUUID();
        return clan.members.stream().anyMatch(m -> m.uuid().equals(uuid));
    }

    /** May this entity (null = nobody) change the block at pos? */
    public static boolean allowed(Level level, BlockPos pos, Entity entity) {
        Clan clan = claimAt(level, pos, 0);
        return clan == null || (entity != null && isMember(clan, actor(entity)));
    }

    /** May something at "from" move blocks or liquid to "to"? */
    public static boolean mayCross(Level level, BlockPos from, BlockPos to) {
        Clan target = claimAt(level, to, 0);
        return target == null || target == claimAt(level, from, 0);
    }

    public static boolean inClaim(Level level, BlockPos pos) {
        return claimAt(level, pos, 0) != null;
    }

    public static boolean nearClaim(Level level, BlockPos pos, int extra) {
        return claimAt(level, pos, extra) != null;
    }

    public static boolean mayDamage(Entity victim, DamageSource source) {
        Level level = victim.level();
        if (!(level instanceof ServerLevel)) return true;
        Entity attacker = source.getEntity();
        Clan victimClaim = claimAt(level, victim.blockPosition(), 0);
        if (attacker == null) {
            return victimClaim == null || !source.is(DamageTypeTags.IS_EXPLOSION);
        }
        attacker = actor(attacker);
        if (attacker == victim) return true;
        if (attacker instanceof ServerPlayer a && victim instanceof ServerPlayer v) {
            for (Clan clan : ClanData.get(((ServerLevel) level).getServer()).clans) {
                if (isMember(clan, a) && isMember(clan, v)) return false;
            }
        }
        // nobody except members can hurt anything inside a claim
        if (victimClaim != null && !isMember(victimClaim, attacker)) return false;
        // and nobody can attack from inside a claim to the outside
        Clan attackerClaim = claimAt(attacker.level(), attacker.blockPosition(), 0);
        return attackerClaim == null || attackerClaim == victimClaim;
    }

    private static InteractionResult deny(ServerPlayer player) {
        player.containerMenu.sendAllDataToRemote();
        return InteractionResult.FAIL;
    }

    static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> mayDamage(entity, source));

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
                !(player instanceof ServerPlayer) || allowed(world, pos, player));

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player instanceof ServerPlayer p
                    && (!allowed(world, hit.getBlockPos(), p)
                    || !allowed(world, hit.getBlockPos().relative(hit.getDirection()), p))) {
                return deny(p);
            }
            return InteractionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayer p && p.getItemInHand(hand).getItem() instanceof BucketItem) {
                Clan clan = claimAt(world, p.blockPosition(), 6);
                if (clan != null && !isMember(clan, p)) return deny(p);
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                player instanceof ServerPlayer p && !allowed(world, entity.blockPosition(), p)
                        ? deny(p) : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                player instanceof ServerPlayer p && !allowed(world, entity.blockPosition(), p)
                        ? deny(p) : InteractionResult.PASS);

        if (FabricLoader.getInstance().isModLoaded("tacz")) hookGuns();
    }

    /** Gun bullets: cancel the block hit (glass, ignition, explosion). Done by reflection so we do not depend on the gun mod. */
    @SuppressWarnings("unchecked")
    private static void hookGuns() {
        try {
            Class<?> eventClass = Class.forName("com.tacz.guns.api.event.server.AmmoHitBlockEvent");
            Class<?> callback = Class.forName("com.tacz.guns.api.event.server.AmmoHitBlockEvent$Callback");
            Event<Object> event = (Event<Object>) eventClass.getField("CALLBACK").get(null);
            Object listener = Proxy.newProxyInstance(callback.getClassLoader(), new Class<?>[]{callback}, (proxy, method, args) -> {
                if (method.getName().equals("post")) {
                    Object hitEvent = args[0];
                    Projectile bullet = (Projectile) eventClass.getMethod("getAmmo").invoke(hitEvent);
                    BlockHitResult hit = (BlockHitResult) eventClass.getMethod("getHitResult").invoke(hitEvent);
                    if (!allowed(bullet.level(), hit.getBlockPos(), bullet.getOwner())) {
                        eventClass.getMethod("setCanceled", boolean.class).invoke(hitEvent, true);
                        bullet.discard();
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "PlusClans gun hook";
                };
            });
            event.register(listener);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("PlusClans: unsupported gun mod version", e);
        }
    }
}
