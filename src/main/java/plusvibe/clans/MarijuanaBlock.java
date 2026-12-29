package plusvibe.clans;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Looks like a fern and grows by itself. */
public class MarijuanaBlock extends TallGrassBlock {
    public MarijuanaBlock(Properties properties) {
        super(properties);
    }

    private static void grow(ServerLevel level, BlockPos pos) {
        BlockState tall = Goods.LARGE_MARIJUANA.defaultBlockState();
        if (tall.canSurvive(level, pos) && level.isEmptyBlock(pos.above())) {
            DoublePlantBlock.placeAt(level, tall, pos, 2);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(8) == 0 && level.getRawBrightness(pos, 0) >= 9) grow(level, pos);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return level.isEmptyBlock(pos.above());
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos);
    }
}
