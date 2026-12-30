package ru.svocraft.aerosani;

/** Ground dynamics in blocks per tick and radians. No client or world state. */
final class AtvDrive {
    static final float LOCK = (float) Math.toRadians(30);
    static final double WHEELBASE = (13.78 + 13.75) / 16;
    static final double BOOST = 1.2;
    private static final double EPS = 0.0001;
    private int reversing;

    static double approach(double from, double to, double step) {
        return from + Math.clamp(to - from, -step, step);
    }

    // Positive SBW rudder turns left. Reduce lock progressively as the tyres load up.
    static float steer(float current, int direction, double speed, float response, boolean slide) {
        double ratio = Math.min(1, Math.abs(speed));
        double limit = LOCK / (1 + (slide ? 0.85 : 2.8) * ratio * ratio);
        double target = direction * limit;
        double step = response * (direction == 0 ? 1.25 : 1) / (1 + ratio * 0.84);
        return (float) approach(current, target, Math.min(step, Math.abs(target - current) * 0.54 + 0.002));
    }

    static double turnDegrees(float steer, double signedSpeed, boolean sliding, boolean ice) {
        double grip = sliding ? 1.04 : ice ? 0.48 : 0.82;
        return -Math.toDegrees(Math.atan(Math.tan(steer) * signedSpeed / WHEELBASE)) * grip;
    }

    double advance(double speed, int throttle, boolean brake, double forward, double reverse,
                   double increment, double drag, double grip) {
        if (brake || throttle == 0) {
            reversing = 0;
            double decel = brake ? 0.085 * grip : drag * (0.65 + Math.abs(speed) * 1.45);
            return approach(speed, 0, decel);
        }
        // Opposite throttle brakes first, with a brief stop before the gearbox changes direction.
        if (speed * throttle < -EPS) {
            reversing = 3;
            return approach(speed, 0, 0.064 * grip);
        }
        if (reversing > 0) {
            reversing--;
            return approach(speed, 0, 0.064 * grip);
        }
        double target = throttle > 0 ? forward : -reverse;
        if (Math.abs(speed) > Math.abs(target)) return approach(speed, target, drag * 1.9);
        double load = Math.min(1, Math.abs(speed) / Math.max(Math.abs(target), 0.01));
        return approach(speed, target, increment * (throttle < 0 ? 0.62 : 1) * (1 - 0.54 * load) * grip);
    }

    // Wheel phase is derived from distance after collision resolution, not the throttle.
    // SBW's renderer multiplies the stored roll by 1.5.
    static float roll(double distance, double yawRadians, double halfTrack, double factor, boolean left) {
        return (float) (-(distance + (left ? 1 : -1) * yawRadians * halfTrack) * factor);
    }

    static int speedKmh(double speed) {
        return (int) Math.round(Math.min(999, Math.abs(speed) * 72));
    }

    static float revs(double speed, float load, boolean running, boolean reverse) {
        if (!running) return 0;
        double ratio = Math.min(1, Math.abs(speed) / (reverse ? 0.25 : BOOST));
        // A short reverse gear has a lower rev limit. Braking isn't reverse throttle.
        float throttle = speed * load < -0.01 ? 0 : Math.abs(load);
        double travel = (reverse ? 2.45 : 5.65) * ratio;
        return (float) Math.min(8, 1.15 + travel * (0.66 + 0.34 * Math.min(1, throttle)) + 0.95 * throttle);
    }
}
