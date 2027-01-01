package ru.svocraft.aerosani;

import com.google.gson.Gson;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Frame data is in vanilla ModelPart units: x, y, z, then three rotations in radians.
 *  The right turn is sampled every 2.5 degrees. A left turn mirrors it about the seat.
 *  The six rigid parts keep their original dimensions, including the slim arm variant. */
public final class AtvRider {
    private record Pose(float[][] body, float[][] inner, float[][] outer,
                        float[][] slimInner, float[][] slimOuter, float[] leg) {}
    private static final Pose POSE = load();

    private static Pose load() {
        var stream = AtvRider.class.getResourceAsStream("/assets/aerosani/poses/atv_driver.json");
        try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, Pose.class);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read ATV driver keyframes", e);
        }
    }

    public static void apply(PlayerModel<?> model, boolean slim, float turn) {
        float key = Math.min(1, Math.abs(turn) / AtvDrive.LOCK) * (POSE.body.length - 1);
        int i = Math.min((int) key, POSE.body.length - 2);
        float t = key - i;
        int mirror = turn > 0 ? -1 : 1;
        pose(model.body, POSE.body, i, t, mirror);
        model.head.setPos(model.body.x, model.body.y, model.body.z);
        // Keep the player's free look. A small visual lead fades out near the look limit.
        model.head.yRot -= turn * 0.52f * Math.max(0, 1 - Math.abs(model.head.yRot) / Mth.HALF_PI);
        pose(turn > 0 ? model.leftArm : model.rightArm, slim ? POSE.slimInner : POSE.inner, i, t, mirror);
        pose(turn > 0 ? model.rightArm : model.leftArm, slim ? POSE.slimOuter : POSE.outer, i, t, mirror);
        leg(model.rightLeg, 1);
        leg(model.leftLeg, -1);
        copyLayers(model);
    }

    private static void pose(ModelPart part, float[][] frames, int i, float t, int mirror) {
        float[] a = frames[i], b = frames[i + 1];
        part.setPos(mirror * Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2]));
        part.setRotation(Mth.lerp(t, a[3], b[3]), mirror * Mth.lerp(t, a[4], b[4]), mirror * Mth.lerp(t, a[5], b[5]));
    }

    private static void leg(ModelPart part, int mirror) {
        // The hip pivot stays inside the torso throughout the steering arc.
        // Let the thigh enter the saddle so that the boot rests on the board.
        float[] p = POSE.leg;
        part.setPos(mirror * p[0], p[1], p[2]);
        part.setRotation(p[3], mirror * p[4], mirror * p[5]);
    }

    private static void copyLayers(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    public static void clear(PlayerModel<?> model) {
        model.head.resetPose();
        model.body.resetPose();
        model.rightArm.resetPose();
        model.leftArm.resetPose();
        model.rightLeg.resetPose();
        model.leftLeg.resetPose();
        copyLayers(model);
    }
}
