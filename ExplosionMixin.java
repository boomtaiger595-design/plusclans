package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {
    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
    private void plusclans$protect(CallbackInfoReturnable<List<BlockPos>> cir) {
        ServerExplosion self = (ServerExplosion) (Object) this;
        List<BlockPos> result = new ArrayList<>(cir.getReturnValue());
        result.removeIf(pos -> !Protection.allowed(self.level(), pos, self.getIndirectSourceEntity()));
        cir.setReturnValue(result);
    }
}
