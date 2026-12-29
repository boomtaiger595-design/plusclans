package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import plusvibe.clans.Goods;

/** During world generation half of the ferns become marijuana. */
@Mixin(SimpleBlockFeature.class)
public abstract class FernSwapMixin {
    @Redirect(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/feature/stateproviders/BlockStateProvider;getState(Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState plusclans$swap(BlockStateProvider provider, RandomSource random, BlockPos pos) {
        BlockState state = provider.getState(random, pos);
        if (state.is(Blocks.FERN) && random.nextBoolean()) return Goods.MARIJUANA.defaultBlockState();
        if (state.is(Blocks.LARGE_FERN) && random.nextBoolean()) return Goods.LARGE_MARIJUANA.defaultBlockState();
        return state;
    }
}
