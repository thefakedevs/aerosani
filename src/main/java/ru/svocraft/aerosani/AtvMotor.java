package ru.svocraft.aerosani;

/** Match both exhaust pulse trains to one tachometer reading, in thousands of RPM. */
final class AtvMotor {
    private AtvMotor() {}

    enum Band {
        IDLE(21.7f), LOAD(57.9f);

        private final float recordedHz;
        Band(float recordedHz) { this.recordedHz = recordedHz; }

        float pitch(float rpm) {
            return Math.clamp(frequency(rpm) / recordedHz, 0.5f, 2f);
        }

        float gain(float rpm) {
            // Equal-power crossfade where both recordings can play at the same frequency.
            float t = Math.clamp((frequency(rpm) - 30f) / 12f, 0f, 1f);
            float blend = t * t * (3 - 2 * t);
            return (float) Math.sqrt(this == IDLE ? 1 - blend : blend);
        }
    }

    private static float frequency(float rpm) {
        return 16.5f + Math.max(0, rpm - 1.15f) * 7.3f;
    }

    static float volume(float rpm, float power) {
        float load = Math.min(1, Math.abs(power));
        return Math.clamp(rpm / 1.15f, 0, 1) * (0.26f + 0.36f * load + 0.38f * Math.clamp(rpm / 8, 0, 1));
    }
}
