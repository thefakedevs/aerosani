package ru.svocraft.aerosani.mixin;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.svocraft.aerosani.Atv;
import ru.svocraft.aerosani.AtvRider;

@Mixin(PlayerModel.class)
abstract class AtvPlayerModelMixin {
    @Shadow @Final private boolean slim;
    @Unique private boolean aerosani$wasDriver;

    // A renderer shares one model across many players. Vanilla does not reset all leg pivots.
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void aerosani$restore(LivingEntity entity, float swing, float amount, float age,
                                   float yaw, float pitch, CallbackInfo ci) {
        if (aerosani$wasDriver) {
            AtvRider.clear((PlayerModel<?>) (Object) this);
            aerosani$wasDriver = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void aerosani$steer(LivingEntity entity, float swing, float amount, float age,
                                 float yaw, float pitch, CallbackInfo ci) {
        if (entity.getVehicle() instanceof Atv atv && atv.getFirstPassenger() == entity) {
            float partial = Mth.clamp(age - entity.tickCount, 0, 1);
            AtvRider.apply((PlayerModel<?>) (Object) this, slim, atv.steering(partial));
            aerosani$wasDriver = true;
        }
    }
}
