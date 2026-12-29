package plusvibe.clans;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A small patch of marijuana, used in forests and plains. */
public class MarijuanaFeature extends Feature<NoneFeatureConfiguration> {
    public MarijuanaFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        boolean placed = false;
        for (int i = 0; i < 24; i++) {
            BlockPos pos = origin.offset(random.nextInt(9) - 4, random.nextInt(5) - 2, random.nextInt(9) - 4);
            boolean tall = random.nextInt(4) == 0;
            BlockState state = (tall ? Goods.LARGE_MARIJUANA : Goods.MARIJUANA).defaultBlockState();
            if (!level.isEmptyBlock(pos) || !state.canSurvive(level, pos)) continue;
            if (tall) {
                if (!level.isEmptyBlock(pos.above())) continue;
                DoublePlantBlock.placeAt(level, state, pos, 2);
            } else {
                level.setBlock(pos, state, 2);
            }
            placed = true;
        }
        return placed;
    }
}
