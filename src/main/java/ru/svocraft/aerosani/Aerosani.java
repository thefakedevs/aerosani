package ru.svocraft.aerosani;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;

@Mod("aerosani")
public final class Aerosani {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,"aerosani");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("aerosani");
    public static final DeferredHolder<EntityType<?>,EntityType<Sled>> NKL = TYPES.register("nkl_26",
        () -> EntityType.Builder.of(Sled::new, MobCategory.MISC).sized(2.6f,2.4f)
            .clientTrackingRange(16).updateInterval(1).fireImmune().build("aerosani:nkl_26"));
    static final DeferredItem<Item> KIT = ITEMS.registerItem("nkl_26", Kit::new, new Item.Properties().stacksTo(1));

    public Aerosani(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(Aerosani::tab);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(KIT);
    }

    private static final class Kit extends Item {
        Kit(Properties props) { super(props); }
        @Override public InteractionResult useOn(UseOnContext ctx) {
            var level = ctx.getLevel();
            var pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            var player = ctx.getPlayer();
            if (player == null || !player.mayUseItemAt(pos, ctx.getClickedFace(), ctx.getItemInHand()))
                return InteractionResult.FAIL;
            if (!level.isClientSide) {
                var sled = NKL.get().create(level);
                if (sled == null) return InteractionResult.FAIL;
                sled.moveTo(Vec3.atBottomCenterOf(pos), player.getYRot(), 0);
                if (!level.noCollision(sled, sled.getBoundingBox()) || !level.addFreshEntity(sled))
                    return InteractionResult.FAIL;
                ctx.getItemInHand().consume(1, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
