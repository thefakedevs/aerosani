package ru.svocraft.aerosani.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.svocraft.aerosani.Atv;

@Mixin(Entity.class)
abstract class AtvRiderBoundsMixin {
    // Movement packets also call setPos after SBW's positionRider on the server.
    // Always rebuild from the unmodified dimensions, including on the very next dismount.
    @ModifyReturnValue(method = "makeBoundingBox", at = @At("RETURN"))
    private AABB aerosani$seatedBounds(AABB original) {
        if ((Object) this instanceof Player rider && rider.getVehicle() instanceof Atv atv) {
            return atv.riderBounds(rider, original);
        }
        return original;
    }
}
