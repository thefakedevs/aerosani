package ru.svocraft.aerosani;

final class Glide {
    // At 20 ticks/s one block per tick equals 72 km/h.
    static double advance(double speed, int coldSkis, int throttle, boolean brake, boolean wet) {
        double limit = (50 + 6.25 * coldSkis) / 72;
        double target = wet || brake ? 0 : throttle > 0 ? limit : throttle < 0 ? -.21 : 0;
        double step = brake || wet ? .049 : throttle == 0 ? .013 - .002 * coldSkis
            : speed * throttle < 0 ? .032 : .014;
        return speed + Math.clamp(target - speed, -step, step);
    }
}
