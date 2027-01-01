package ru.svocraft.aerosani;

import com.atsuishio.superbwarfare.client.model.entity.VehicleModelInstance;
import com.atsuishio.superbwarfare.client.renderer.entity.BasicVehicleRenderer;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="aerosani", value=Dist.CLIENT)
public final class SledRenderer extends BasicVehicleRenderer {
    public SledRenderer(EntityRendererProvider.Context context) { super(context); }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Aerosani.NKL.get(), SledRenderer::new);
        event.registerEntityRenderer(Aerosani.ATV.get(), AtvRenderer::new);
    }

    @Override public void transformCustomModelPart(VehicleEntity entity, VehicleModelInstance model,
            PoseStack stack, float yaw, float tick) {
        super.transformCustomModelPart(entity, model, stack, yaw, tick);
        Sled sled = (Sled) entity;
        var client = net.minecraft.client.Minecraft.getInstance();
        var glazing = model.getBone("move_glass");
        if (glazing != null) glazing.visible = !(client.options.getCameraType().isFirstPerson()
                && client.player != null && sled.getFirstPassenger() == client.player);
        float turn = Mth.lerp(tick, sled.getRudderRotO(), sled.getRudderRot());
        for (int i = 0; i < 4; i++) {
            var ski = model.getBone("move_ski" + i);
            // Rear pair (0, 1) countersteers relative to the front pair (2, 3).
            if (ski != null) ski.rotation.rotationY(i < 2 ? -turn : turn);
        }
        double kmh = Mth.lerp(tick, sled.getAbsoluteSpeedO(), sled.getAbsoluteSpeed()) * 72;
        rotateDial(model, "move_speed", 120 - 3 * Mth.clamp(kmh, 0, 80));
        rotateDial(model, "move_course", 180 - Mth.rotLerp(tick, sled.yRotO, sled.getYRot()));
        rotateDial(model, "move_hull", 120 - 240 * Mth.clamp(sled.getHealth()/sled.getMaxHealth(), 0, 1));
        rotateDial(model, "move_wheel", turn * 180);
        var prop = model.getBone("move_propeller");
        if (prop != null) prop.rotation.rotationZ(Mth.lerp(tick, sled.previousRotor, sled.rotor));
    }

    private static void rotateDial(VehicleModelInstance model, String name, double degrees) {
        var part = model.getBone(name);
        if (part != null) part.rotation.rotationZ((float)Math.toRadians(degrees));
    }
}
