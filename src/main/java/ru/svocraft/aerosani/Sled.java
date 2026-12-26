package ru.svocraft.aerosani;

import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity;
import com.atsuishio.superbwarfare.tools.DamageTypeTool;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import java.util.UUID;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Sled extends VehicleEntity {
    float rotor, previousRotor;

    public Sled(EntityType<? extends Sled> type, Level level) { super(type, level); }

    private boolean passingThrough;

    @Override public boolean hurt(DamageSource source, float amount) {
        // SBW can redirect part of a passenger hit back to the hull.
        if (passingThrough || amount <= 0) return false;
        float before = getHealth();
        boolean result = super.hurt(source, amount);
        // SBW already continues the ray for high-penetration projectiles.
        if (level().isClientSide || getHealth() >= before || getPassengers().isEmpty()
                || !(source.getDirectEntity() instanceof ProjectileEntity bullet)
                || bullet.getBypassArmorRate() >= 1 || bullet.isBeast() || !DamageTypeTool.isGunDamage(source))
            return result;

        Vec3 start = bullet.position();
        // A tick can end just inside the skin. Continue along the same line across the cabin.
        Vec3 velocity = bullet.getDeltaMovement();
        Vec3 end = start.add(velocity).add(velocity.normalize().scale(5));
        LivingEntity target = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (var passenger : getPassengers()) {
            if (!(passenger instanceof LivingEntity living) || !living.isAlive()) continue;
            var hit = living.getBoundingBox().clip(start, end);
            if (hit.isPresent() && hit.get().distanceToSqr(start) < nearest) {
                nearest = hit.get().distanceToSqr(start);
                target = living;
            }
        }
        if (target == null || (target instanceof Player victim && source.getEntity() instanceof Player shooter
                && !shooter.canHarmPlayer(victim))) return result;
        passingThrough = true;
        try {
            // SBW applies the armour-piercing and ordinary portions separately.
            target.invulnerableTime = 0;
            target.hurt(source, amount * .8f);
        } finally {
            passingThrough = false;
        }
        return result;
    }

    // SBW also exposes named firing paths. Enforce the station on all three.
    private boolean gunner(LivingEntity user) {
        return !level().isClientSide && user != null && user == getNthEntity(1) && hasWeapon(1);
    }

    @Override public void vehicleShoot(LivingEntity user, UUID id, Vec3 target) {
        if (gunner(user)) super.vehicleShoot(user, id, target);
    }

    @Override public void vehicleShoot(LivingEntity user, String name, Vec3 target) {
        if (gunner(user) && "MachineGun".equals(name)) super.vehicleShoot(user, name, target);
    }

    @Override public void vehicleShoot(LivingEntity user, String name, UUID id, Vec3 target) {
        if (gunner(user) && "MachineGun".equals(name)) super.vehicleShoot(user, name, id, target);
    }

    private boolean fast(double x, double z) {
        var p = BlockPos.containing(x, getY(), z);
        var ground = level().getBlockState(p.below());
        return ground.is(BlockTags.ICE) || ground.is(BlockTags.SNOW) || level().getBlockState(p).is(BlockTags.SNOW);
    }

    @Override public void travel() {
        boolean driving = getFirstPassenger() != null && getHealth() > 0;
        int steer = driving ? (rightInputDown() ? 1 : 0) - (leftInputDown() ? 1 : 0) : 0;
        setRudderRot(Mth.lerp(.22f, getRudderRot(), -.39f * steer));
        Vec3 velocity = getDeltaMovement();
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        double speed = velocity.dot(forward);
        if (onGround()) {
            setYRot(getYRot() - (float)(getRudderRot() * 7 * Mth.clamp(speed * 2, -1, 1)));
            forward = Vec3.directionFromRotation(0, getYRot()).normalize();
            Vec3 side = new Vec3(forward.z, 0, -forward.x);
            int cold = 0;
            for (int i = 0; i < 4; i++) {
                Vec3 ski = position().add(forward.scale(i < 2 ? 1.53 : -1.53)).add(side.scale((i % 2 == 0) ? 1.09 : -1.09));
                if (fast(ski.x, ski.z)) cold++;
            }
            boolean brake = driving && upInputDown();
            int throttle = driving && !brake ? (forwardInputDown() ? 1 : 0) - (backInputDown() ? 1 : 0) : 0;
            double longitudinal = Glide.advance(velocity.dot(forward), cold, throttle, brake, isInWater());
            double drift = velocity.dot(side) * (.68 + cold * .06);
            Vec3 slide = forward.scale(longitudinal).add(side.scale(drift));
            double cap = (50 + 6.25 * cold) / 72;
            double maximum = Math.max(cap, velocity.horizontalDistance() - .014);
            if (slide.length() > maximum) slide = slide.normalize().scale(maximum);
            setDeltaMovement(slide.add(0, velocity.y * .92, 0));
            setPower((float)(longitudinal * .96));
        } else {
            setDeltaMovement(velocity.multiply(.99, .98, .99));
        }
        previousRotor = rotor;
        rotor += Math.abs(getPower()) * 1.95f + (driving ? .16f : 0);
    }

    @Override public float getEngineSoundVolume() { return .65f * Math.abs(getPower()); }
}
