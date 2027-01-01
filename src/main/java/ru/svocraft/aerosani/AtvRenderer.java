package ru.svocraft.aerosani;

import com.atsuishio.superbwarfare.client.model.entity.VehicleModelInstance;
import com.atsuishio.superbwarfare.client.renderer.entity.BasicVehicleRenderer;
import com.atsuishio.superbwarfare.config.client.DisplayConfig;
import com.atsuishio.superbwarfare.entity.vehicle.VehicleModelEntry;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.tools.RenderDistanceHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class AtvRenderer extends BasicVehicleRenderer {
    public AtvRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public VehicleModelEntry getCurrentModelEntry(PoseStack stack, VehicleEntity entity) {
        var entries = entity.getModelEntries();
        if (entries.isEmpty()) return null;
        if (entries.size() == 1) return entries.getFirst();
        // SBW sorts by ascending distance and tests the first match. Test the farthest
        // first and preserve the gap between levels when the global minimum is higher.
        int minimum = DisplayConfig.VEHICLE_LOD_DISTANCE.get();
        if (minimum < 0) return entries.getFirst();
        int offset = Math.max(0, minimum - entries.get(1).getLodDistance());
        for (int i = entries.size() - 1; i > 0; i--) {
            var entry = entries.get(i);
            if (RenderDistanceHelper.shouldRenderLOD(entity, stack, (double) entry.getLodDistance() + offset))
                return entry;
        }
        return entries.getFirst();
    }

    @Override public void transformCustomModelPart(VehicleEntity entity, VehicleModelInstance model,
            PoseStack stack, float yaw, float tick) {
        // SBW handles the four Wheel groups, including the front Y turn followed by local X roll.
        super.transformCustomModelPart(entity, model, stack, yaw, tick);
        var control = model.getBone("move_control");
        if (control != null) control.rotation.rotationY(((Atv) entity).steering(tick));
    }

    @Override public void renderCustomPart(VehicleEntity entity, VehicleModelInstance model,
            PoseStack stack, float yaw, float tick, MultiBufferSource buffers, int light) {
        super.renderCustomPart(entity, model, stack, yaw, tick, buffers, light);
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        double distance = camera.getPosition().distanceToSqr(entity.position());
        if (entity.isWreck() || distance > 24 * 24) return;
        Atv atv = (Atv) entity;
        if (atv.powered()) AtvPanel.lights(stack, buffers, atv.braking(atv.signedSpeed(tick)));
        if (distance > 12 * 12) return;

        var control = model.getBone("move_control");
        if (control == null) return;
        stack.pushPose();
        // Follow the same SBW bone as the mirrors and grips, including its nonzero pivot.
        stack.mulPose(control.getGlobalTransform(model));
        stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        stack.translate(0, 21.04, -12.59);
        AtvPanel.render(atv, stack, buffers, tick, light);
        stack.popPose();
    }
}
