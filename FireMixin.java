package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(FireBlock.class)
public abstract class FireMixin {
    // fire does not spread or burn blocks in or next to a claim
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void plusclans$protect(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (Protection.nearClaim(level, pos, 5)) ci.cancel();
    }
}
