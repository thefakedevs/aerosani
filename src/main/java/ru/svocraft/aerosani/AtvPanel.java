package ru.svocraft.aerosani;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The instruments and four lamp faces share an atlas and a render type. */
final class AtvPanel {
    private static final ResourceLocation ATLAS =
        ResourceLocation.fromNamespaceAndPath("aerosani", "textures/bedrock/vehicle/atv_panel.png");
    private static final int WHITE = 0xffffffff, OFF = 0xff242e29;
    private static final float UNIT = 2.27f / 72;
    private static final float FACE = 1.119f, PRINT = 1.137f;

    static void lights(PoseStack stack, MultiBufferSource buffers, boolean brake) {
        var out = buffers.getBuffer(RenderType.entityCutout(ATLAS));
        stack.pushPose();
        stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        for (int side = -1; side <= 1; side += 2) {
            // Lens centres and outward normals from the baked headlamp and stern faces.
            stack.pushPose();
            stack.translate(side * 6.678, 12.27, -21.365);
            stack.mulPose(Axis.YP.rotationDegrees(180 - side * 6));
            stack.mulPose(Axis.ZP.rotationDegrees(-side * 4));
            quad(out, stack.last(), LightTexture.FULL_BRIGHT, 0, 0, 0, 4.12f, 2.14f, 0, 80, 28, 14, WHITE);
            stack.popPose();
            stack.pushPose();
            stack.translate(side * 6.166, 12.45, 21.422);
            stack.mulPose(Axis.YP.rotationDegrees(side * 7));
            quad(out, stack.last(), LightTexture.FULL_BRIGHT, 0, 0, 0, 4.12f, 1.08f, 32, 80, 24, 6,
                brake ? WHITE : 0xff932425);
            stack.popPose();
        }
        stack.popPose();
    }

    static void render(Atv atv, PoseStack stack, MultiBufferSource buffers, float tick, int ambient) {
        double speed = atv.signedSpeed(tick);
        float charge = atv.hasEnergyStorage() ? (float) atv.getEnergy() / atv.getMaxEnergy() : 1;
        boolean powered = atv.powered();
        int light = powered ? LightTexture.FULL_BRIGHT : ambient;
        var out = buffers.getBuffer(RenderType.entityCutout(ATLAS));
        stack.mulPose(Axis.XP.rotationDegrees(-36));
        var pose = stack.last();
        quad(out, pose, light, -1.28f, 0.05f, FACE, 2.3f, 2.33f, 0, 0, 64, 64, WHITE);
        quad(out, pose, light, 1.27f, 0.14f, FACE, 2.28f, 1.29f, 72, 0, 72, 36, WHITE);
        if (powered) {
            int kmh = AtvDrive.speedKmh(speed);
            int gear = kmh == 0 ? 10 : speed < 0 ? 12 : 11; // N, D, R
            glyph(out, pose, light, gear, 0.48f, -0.035f, 0.054f);
            int count = kmh >= 100 ? 3 : kmh >= 10 ? 2 : 1;
            number(out, pose, light, kmh, count, 1.205f, -0.035f, count == 3 ? 0.065f : 0.078f);
            int percent = Mth.clamp(Math.round(100 * atv.getHealth() / atv.getMaxHealth()), 0, 100);
            number(out, pose, light, percent, 3, -1.28f, -0.61f, 0.035f);
            int bars = Mth.clamp(Math.round(charge * 15), 0, 15);
            if (bars > 0) {
                float w = bars * 4 * UNIT;
                quad(out, pose, light, 1.27f - 30 * UNIT + w / 2, 0.534f, PRINT, w, 0.144f, 78, 42, bars * 4, 4, WHITE);
            }
        }
        boolean fault = atv.getLeftWheelDamaged() || atv.getRightWheelDamaged() || atv.getMainEngineDamaged();
        lamp(out, pose, light, 0.55f, powered ? 0xff4bffd2 : OFF);
        lamp(out, pose, light, 1.07f, fault || charge < 0.15f ? 0xffffac28 : OFF);
        lamp(out, pose, light, 1.59f, powered && atv.braking(speed) ? 0xffff3934 : OFF);

        stack.pushPose();
        stack.translate(-1.28, 0.05, 0);
        stack.mulPose(Axis.ZP.rotationDegrees(135 - 33.75f * Mth.clamp(atv.rpm(tick), 0, 8)));
        quad(out, stack.last(), light, 0, 0.356f, 1.163f, 0.31f, 1.10f, 111, 64, 8, 32, WHITE);
        stack.popPose();
    }

    private static void number(VertexConsumer out, PoseStack.Pose pose, int light, int value, int digits,
                               float x, float y, float scale) {
        float right = x + (digits - 1) * 2.5f * scale;
        for (int i = 0; i < digits; i++) {
            glyph(out, pose, light, value % 10, right - 5 * i * scale, y, scale);
            value /= 10;
        }
    }

    private static void glyph(VertexConsumer out, PoseStack.Pose pose, int light, int digit,
                              float x, float y, float scale) {
        quad(out, pose, light, x, y, PRINT, 4 * scale, 7 * scale, digit * 8 + 1, 69, 4, 7, WHITE);
    }

    private static void lamp(VertexConsumer out, PoseStack.Pose pose, int light, float x, int color) {
        quad(out, pose, light, x, -0.82f, PRINT, 0.323f, 0.194f, 152, 2, 4, 4, color);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, int light,
                             float x, float y, float z, float w, float h,
                             int u, int v, int width, int height, int color) {
        float x0 = x - w / 2, x1 = x + w / 2, y0 = y - h / 2, y1 = y + h / 2;
        vertex(out, pose, light, x0, y0, z, u, v + height, color);
        vertex(out, pose, light, x1, y0, z, u + width, v + height, color);
        vertex(out, pose, light, x1, y1, z, u + width, v, color);
        vertex(out, pose, light, x0, y1, z, u, v, color);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, int light,
                               float x, float y, float z, int u, int v, int color) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u / 160f, v / 96f)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
