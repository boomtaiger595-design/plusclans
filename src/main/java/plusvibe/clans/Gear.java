package plusvibe.clans;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Armor with potion effects and the PNV helmet. */
public final class Gear {
    static final String EFFECTS = "plusclans_effects";
    static final String PNV = "plusclans_pnv";
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static String effectsOf(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(EFFECTS, "");
    }

    public static boolean isPnv(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(PNV, false);
    }

    static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(PlusClans.ID, "effect_armor"),
                EffectArmorRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(PlusClans.ID, "pnv"),
                PnvRecipe.SERIALIZER);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) apply(player);
        });
    }

    /** Our effects are recognised as: infinite, ambient, without particles. */
    private static boolean ours(MobEffectInstance effect) {
        return effect.isInfiniteDuration() && effect.isAmbient() && !effect.isVisible();
    }

    private static void apply(ServerPlayer player) {
        // effect -> number of worn pieces
        Map<Holder<MobEffect>, Integer> wanted = new HashMap<>();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            for (String id : effectsOf(stack).split(",")) {
                if (id.isEmpty()) continue;
                BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(id)).ifPresent(effect -> wanted.merge(effect, 1, Integer::sum));
            }
        }
        if (isPnv(player.getItemBySlot(EquipmentSlot.HEAD))) wanted.put(MobEffects.NIGHT_VISION, 1);

        List<Holder<MobEffect>> remove = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (!ours(effect)) continue;
            Integer pieces = wanted.get(effect.getEffect());
            if (pieces == null || pieces - 1 != effect.getAmplifier()) remove.add(effect.getEffect());
        }
        remove.forEach(player::removeEffect);

        wanted.forEach((effect, pieces) -> {
            MobEffectInstance active = player.getEffect(effect);
            if (active != null && ours(active) && active.getAmplifier() == pieces - 1) return;
            player.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, pieces - 1, true, false, true));
        });
    }
}
