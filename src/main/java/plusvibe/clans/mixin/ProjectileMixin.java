package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "mayInteract", at = @At("HEAD"), cancellable = true)
    private void plusclans$protect(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!Protection.allowed(level, pos, (Projectile) (Object) this)) cir.setReturnValue(false);
    }
}
