package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(Level.class)
public abstract class DestroyMixin {
    // wither, ravager, zombies breaking doors
    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void plusclans$protect(BlockPos pos, boolean drop, Entity entity, int limit, CallbackInfoReturnable<Boolean> cir) {
        if (entity != null && !Protection.allowed((Level) (Object) this, pos, entity)) cir.setReturnValue(false);
    }
}
