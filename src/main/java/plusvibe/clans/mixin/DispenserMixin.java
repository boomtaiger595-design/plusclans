package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(DispenserBlock.class)
public abstract class DispenserMixin {
    @Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
    private void plusclans$protect(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (!Protection.mayCross(level, pos, pos.relative(state.getValue(DispenserBlock.FACING)))) ci.cancel();
    }
}
