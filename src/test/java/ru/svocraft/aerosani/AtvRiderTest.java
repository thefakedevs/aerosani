package ru.svocraft.aerosani;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.Test;

import static org.junit.Assert.*;

public class AtvRiderTest {
    private static PlayerModel<?> player(boolean slim) {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        return new PlayerModel<>(LayerDefinition.create(mesh, 64, 64).bakeRoot(), slim);
    }

    private static Quaternionf rotation(ModelPart p) {
        return new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot);
    }

    private static float[] pose(ModelPart part) {
        return new float[]{part.x, part.y, part.z, part.xRot, part.yRot, part.zRot};
    }

    private static void hip(ModelPart body, ModelPart leg, ModelPart pants) {
        // Put the actual pivot in the local coordinates of the vanilla 8 x 12 x 4 torso.
        var pivot = new Vector3f(leg.x - body.x, leg.y - body.y, leg.z - body.z)
            .rotate(rotation(body).conjugate());
        assertTrue(Math.abs(pivot.x) < 3.8 && Math.abs(pivot.z) < 1.8);
        assertTrue(pivot.y > 10 && pivot.y < 11.8);
        assertArrayEquals(pose(leg), pose(pants), 0);
    }

    private static Vector3f wrist(ModelPart arm, boolean slim, int side) {
        var tip = new Vector3f(-side * (slim ? 0.5f : 1f), 10, 0)
            .rotate(rotation(arm)).add(arm.x, arm.y, arm.z);
        // Vanilla player scale, seat origin and handlebar pivot in sixteenths of a block.
        return tip.mul(-0.9375f, -0.9375f, 0.9375f).add(0, 27.464f - 19.28f, -2.81f + 12.41f);
    }

    @Test public void hipsStayAttachedAndHandsFollowTheBar() {
        for (boolean slim : new boolean[]{true, false}) {
            var model = player(slim);
            var neutral = pose(model.rightLeg);
            AtvRider.apply(model, slim, 0);
            var right = wrist(model.rightArm, slim, 1);
            var left = wrist(model.leftArm, slim, -1);
            for (int step = -120; step <= 120; step++) {
                float angle = step * AtvDrive.LOCK / 120;
                AtvRider.clear(model);
                AtvRider.apply(model, slim, angle);
                hip(model.body, model.rightLeg, model.rightPants);
                hip(model.body, model.leftLeg, model.leftPants);
                float r = wrist(model.rightArm, slim, 1).rotateY(-angle).distance(right);
                float l = wrist(model.leftArm, slim, -1).rotateY(-angle).distance(left);
                assertTrue("Wrist drift " + r + " / " + l, r < 1.2 && l < 1.2);
            }
            AtvRider.clear(model);
            assertArrayEquals(neutral, pose(model.rightLeg), 0);
        }
    }
}
