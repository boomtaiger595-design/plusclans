package plusvibe.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin(PistonStructureResolver.class)
public abstract class PistonMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private BlockPos pistonPos;
    @Shadow @Final private BlockPos startPos;
    @Shadow @Final private Direction pushDirection;
    @Shadow @Final private List<BlockPos> toPush;
    @Shadow @Final private List<BlockPos> toDestroy;

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void plusclans$protect(CallbackInfoReturnable<Boolean> cir) {
        List<BlockPos> touched = new ArrayList<>(toPush);
        touched.addAll(toDestroy);
        touched.add(startPos);
        for (BlockPos pos : touched) {
            if (!Protection.mayCross(level, pistonPos, pos)
                    || !Protection.mayCross(level, pistonPos, pos.relative(pushDirection))) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
