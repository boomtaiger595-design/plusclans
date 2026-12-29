package plusvibe.clans;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;

/** Hold right click (spyglass pose), release to exhale. */
public class CigaretteItem extends Item {
    private static final int MIN_TICKS = 10;
    // nausea fades in slowly, so this short time only reaches part of full strength
    private static final int NAUSEA_TICKS = 160;

    public CigaretteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPYGLASS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (getUseDuration(stack, entity) - timeLeft < MIN_TICKS || !(entity instanceof ServerPlayer player)) return false;
        Vec3 mouth = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.15, 0);
        Set<ServerPlayer> viewers = new LinkedHashSet<>(PlayerLookup.tracking(player));
        viewers.add(player);
        for (ServerPlayer viewer : viewers) {
            ServerPlayNetworking.send(viewer, new Net.Smoke(mouth.x, mouth.y, mouth.z));
        }
        player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, NAUSEA_TICKS, 0, false, false, false));
        stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return true;
    }
}
