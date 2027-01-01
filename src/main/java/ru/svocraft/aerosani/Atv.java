package ru.svocraft.aerosani;

import com.atsuishio.superbwarfare.data.vehicle.subdata.EngineInfo;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Atv extends VehicleEntity {
    private final AtvDrive drive = new AtvDrive();
    private AtvAudio audio;
    private float rpm, previousRpm;
    private double roadSpeed, previousSpeed;

    public Atv(EntityType<? extends Atv> type, Level level) {
        super(type, level);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        // SBW 0.8.9.2 treats a null attacker and a missing last driver as the same
        // entity. Attribute ownerless TNT to the charge so parked ATVs take the
        // same blast damage. Keep the original damage type and SBW damage pipeline.
        if (source.is(DamageTypes.EXPLOSION) && source.getEntity() == null
                && source.getDirectEntity() instanceof PrimedTnt tnt && getLastDriver() == null) {
            source = new DamageSource(source.typeHolder(), tnt);
        }
        return super.hurt(source, amount);
    }

    private boolean hasDriver() {
        return getFirstPassenger() != null && !isWreck() && getHealth() > 0;
    }

    boolean powered() {
        return hasDriver() && (!hasEnergyStorage() || getEnergy() > 0);
    }

    // SBW normally uses nonzero throttle. The ATV idles at rest and on overrun.
    @Override public boolean engineRunning() { return powered(); }

    // SBW can leave a small gap between a wheel vehicle and the supporting block.
    BlockPos tyreContact() { return getOnPos(0.2f); }

    boolean slidingTyres() {
        return super.vehicleSkip() && powered() && !isInFluidType()
            && getDeltaMovement().horizontalDistanceSqr() > 0.04;
    }

    @Override public boolean vehicleSkip() {
        if (!slidingTyres() || getDeltaMovement().horizontalDistanceSqr() < 0.09) return false;
        var surface = level().getBlockState(tyreContact());
        return !surface.isAir() && !surface.is(BlockTags.ICE) && !surface.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    boolean braking(double speed) {
        return upInputDown() || (forwardInputDown() && backInputDown())
            || (speed > 0.01 && backInputDown()) || (speed < -0.01 && forwardInputDown());
    }

    // SBW sends key transitions. A departing driver's key-up may never reach this vehicle.
    private void releaseControls() {
        processInput((short) 0);
        setPower(0);
    }

    @Override protected void removePassenger(Entity rider) {
        boolean driver = getFirstPassenger() == rider;
        super.removePassenger(rider);
        if (driver && !level().isClientSide) releaseControls();
    }

    @Override public boolean changeSeat(Entity rider, int index) {
        boolean driver = getFirstPassenger() == rider;
        if (!super.changeSeat(rider, index)) return false;
        if (driver && !level().isClientSide) releaseControls();
        return true;
    }

    @Override public Vec3 getDismountLocationForIndex(LivingEntity rider, int index) {
        Vec3 exit = super.getDismountLocationForIndex(rider, index);
        if (index < 0 || index > 1 || DismountHelper.canDismountTo(level(), exit, rider, Pose.STANDING))
            return exit;
        Vec3 other = super.getDismountLocationForIndex(rider, 1 - index);
        return DismountHelper.canDismountTo(level(), other, rider, Pose.STANDING) ? other : super.dismount(rider);
    }

    // SBW calls this after LivingEntity.dismountVehicle has chosen the final position.
    // ServerPlayer.dismountTo only sets the server position. Unseat the client before
    // syncing the sideways jump, or its next move can send it back into the chassis.
    @Override public void removeSeatIndexTag(Entity rider) {
        super.removeSeatIndexTag(rider);
        if (rider instanceof ServerPlayer player && !player.isPassenger() && player.isAlive()
                && !player.isChangingDimension() && player.level() == level() && player.connection != null) {
            player.connection.send(new ClientboundSetPassengersPacket(this));
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
    }

    /** SBW supplies the inputs, energy storage, engine settings, damage and terrain contact. */
    @Override public void travel() {
        // VehicleEntity lazily decodes the data pack on its first travel tick.
        if (getEngineInfo() == null) super.travel();
        if (!(getEngineInfo() instanceof EngineInfo.Wheel wheel)) return;

        boolean occupied = hasDriver();
        boolean running = occupied && (!hasEnergyStorage() || getEnergy() > 0);
        int input = running ? (forwardInputDown() ? 1 : 0) - (backInputDown() ? 1 : 0) : 0;
        int direction = occupied ? (leftInputDown() ? 1 : 0) - (rightInputDown() ? 1 : 0) : 0;
        boolean brake = !occupied || upInputDown() || (forwardInputDown() && backInputDown());
        boolean slide = occupied && upInputDown() && direction != 0;
        Vec3 v = getDeltaMovement();
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        double speed = v.dot(forward);
        float rudder = AtvDrive.steer(getRudderRot(), direction, speed, wheel.getSteeringSpeed(), slide);
        setRudderRot(rudder);
        double condition = (getMainEngineDamaged() ? 0.39 : 1)
            * (getLeftWheelDamaged() ? 0.69 : 1) * (getRightWheelDamaged() ? 0.69 : 1);
        boolean wet = isInFluidType();
        if (wet) condition *= 0.34;
        double max = wheel.getMaxForwardSpeedRate() * condition * (sprintInputDown() ? AtvDrive.BOOST : 1);
        double reverse = wheel.getMaxBackwardSpeedRate() * condition;
        setTargetSpeed(input < 0 ? reverse : max);

        if (onGround()) {
            boolean ice = level().getBlockState(getOnPos()).is(BlockTags.ICE);
            double yaw = AtvDrive.turnDegrees(rudder, speed, slide, ice);
            if (getLeftWheelDamaged() != getRightWheelDamaged())
                yaw += (getLeftWheelDamaged() ? -0.75 : 0.75) * speed;
            setYRot(getYRot() + (float) yaw);
            forward = Vec3.directionFromRotation(0, getYRot());
            Vec3 lateral = new Vec3(forward.z, 0, -forward.x);
            double grip = (ice ? 0.52 : wet ? 0.69 : 1) * (slide ? 0.52 : 1);
            double next = drive.advance(v.dot(forward), input, brake, max, reverse,
                wheel.getIncrement(), wheel.getDecrement(), grip);
            double drift = v.dot(lateral) * (slide ? 0.91 : ice ? 0.875 : wet ? 0.64 : 0.38);
            if (Math.abs(drift) < 0.0005) drift = 0;
            setDeltaMovement(forward.scale(next).add(lateral.scale(drift)).add(0, v.y * 0.97, 0));
        } else {
            // No thrust or mid-air steering. SBW applies gravity, contact resolution and step-up.
            setDeltaMovement(wet ? v.multiply(0.82, 0.88, 0.82) : v.multiply(0.995, 0.99, 0.995));
        }
        float demand = running && !brake ? input * (sprintInputDown() && input > 0 ? 1.15f : 1) : 0;
        setPower((float) AtvDrive.approach(getPower(), demand, demand == 0 ? 0.16 : 0.105));
        if (running && hasEnergyStorage() && !level().isClientSide) {
            consumeEnergy((int) Math.round(wheel.getEnergyCostRate() * Math.abs(getPower())));
        }
    }

    @Override public void baseTick() {
        double x = getX(), z = getZ();
        float yaw = getYRot();
        super.baseTick();
        if (decoyInputDown() && powered()) horn();
        if (!(getEngineInfo() instanceof EngineInfo.Wheel wheel)) return;

        double turn = Math.toRadians(Mth.wrapDegrees(getYRot() - yaw));
        Vec3 axis = Vec3.directionFromRotation(0, Mth.rotLerp(0.5f, yaw, getYRot()));
        double distance = (getX() - x) * axis.x + (getZ() - z) * axis.z;
        if (Math.abs(distance) > 2.5) distance = 0; // Do not spin on teleport.
        double track = wheel.getWheelDifferential();
        double scale = wheel.getWheelRotSpeed();
        setLeftWheelRot(getLeftWheelRot() + AtvDrive.roll(distance, turn, track, scale, true));
        setRightWheelRot(getRightWheelRot() + AtvDrive.roll(distance, turn, track, scale, false));
        // Rebase both interpolation endpoints together on long journeys.
        float wrap = (float) (Math.PI * 2 / 1.5 * 256);
        if (Math.abs(getLeftWheelRot()) > wrap) {
            float shift = Math.copySign(wrap, getLeftWheelRot());
            setLeftWheelRotO(getLeftWheelRotO() - shift);
            setLeftWheelRot(getLeftWheelRot() - shift);
        }
        if (Math.abs(getRightWheelRot()) > wrap) {
            float shift = Math.copySign(wrap, getRightWheelRot());
            setRightWheelRotO(getRightWheelRotO() - shift);
            setRightWheelRot(getRightWheelRot() - shift);
        }
        // A position correction can roll the wheels but must not rev the motor.
        // Project the post-collision velocity onto the chassis to exclude bumps and side slip.
        previousSpeed = roadSpeed;
        double longitudinal = getDeltaMovement().dot(Vec3.directionFromRotation(0, getYRot()));
        roadSpeed = Mth.lerp(0.47, roadSpeed, longitudinal);
        previousRpm = rpm;
        boolean running = powered();
        rpm = Mth.lerp(0.32f, rpm, AtvDrive.revs(roadSpeed, getPower(), running, roadSpeed < -0.01));
        if (level().isClientSide && running) {
            if (audio == null) audio = new AtvAudio();
            audio.tick(this);
        }
    }

    public float steering(float partialTick) {
        return Mth.lerp(partialTick, getRudderRotO(), getRudderRot());
    }

    float rpm(float partialTick) { return Mth.lerp(partialTick, previousRpm, rpm); }
    double signedSpeed(float partialTick) { return Mth.lerp(partialTick, previousSpeed, roadSpeed); }

    @Override public float getEngineSoundVolume() {
        if (!powered() || getEngineInfo() == null) return 0;
        return getEngineInfo().getEngineSoundVolume() * AtvMotor.volume(rpm, getPower());
    }

    // The SBW horn instance applies a further three-tick gain ramp up to 3x.
    @Override public void horn() { setHornVolume(0.27f); }

    public AABB riderBounds(Player rider, AABB original) {
        int index = getSeatIndex(rider);
        var front = getSeat(0);
        var rear = getSeat(1);
        // While mounting, SBW may not have received the seat map yet.
        if (index < 0 || index > 1 || front == null || rear == null) return original;
        return AtvSeats.bounds(getVehicleTransform(1), (index == 0 ? front : rear).getPosition(),
            front.getPosition(), rear.getPosition(), original.getXsize(), original.getYsize());
    }
}
