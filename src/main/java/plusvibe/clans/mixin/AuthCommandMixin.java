package plusvibe.clans.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import plusvibe.clans.Auth;

/** Before login only /login and /reg work. */
@Mixin(Commands.class)
public abstract class AuthCommandMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void plusclans$requireLogin(ParseResults<CommandSourceStack> parse, String command, CallbackInfo ci) {
        if (parse.getContext().getSource().getEntity() instanceof ServerPlayer player && Auth.isLocked(player)
                && !command.startsWith("login ") && !command.startsWith("reg ")) {
            player.displayClientMessage(Component.literal("Log in first."), false);
            ci.cancel();
        }
    }
}
