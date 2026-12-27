package plusvibe.clans.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import plusvibe.clans.Protection;

@Mixin({ArmorStand.class, BlockAttachedEntity.class, VehicleEntity.class})
public abstract class DecorationMixin {
    // item frames, paintings, armor stands, boats, minecarts
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void plusclans$protect(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!Protection.mayDamage((Entity) (Object) this, source)) cir.setReturnValue(false);
    }
}
