package plusvibe.clans.mixin.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Above the head: bold clan line with the icon on top, plain white nick under it. */
@Mixin(AvatarRenderer.class)
public abstract class NameTagMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void plusclans$clanTag(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (state.nameTag == null || !(avatar.getTeam() instanceof PlayerTeam team) || !team.getName().startsWith("pc_")) return;
        String icon = team.getName().endsWith("_owner") ? "\u2654 " : team.getName().endsWith("_warrior") ? "\u2694 " : "";
        ChatFormatting color = team.getColor();
        state.scoreText = Component.literal(avatar.getName().getString()).withStyle(ChatFormatting.WHITE);
        state.nameTag = Component.literal(icon)
                .append(team.getDisplayName().copy().withStyle(ChatFormatting.BOLD))
                .withStyle(color);
    }
}
