package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(FarmBlock.class)
public abstract class FarmMixin {
    @Inject(method = "turnToDirt", at = @At("HEAD"), cancellable = true)
    private static void plusclans$protect(Entity entity, BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (entity != null && !Protection.allowed(level, pos, entity)) ci.cancel();
    }
}
