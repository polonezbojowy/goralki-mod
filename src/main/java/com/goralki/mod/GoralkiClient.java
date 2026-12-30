package com.goralki.mod;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only setup. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GoralkiClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(GoralkiMod.THROWN_COCONUT.get(), ThrownItemRenderer::new);
        e.registerEntityRenderer(GoralkiMod.THROWN_GORALKI.get(), ThrownItemRenderer::new);
        e.registerEntityRenderer(GoralkiMod.DEALER.get(), DealerRenderer::new);
        e.registerEntityRenderer(GoralkiMod.BANK_GUARD.get(), GuardRenderer::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> MenuScreens.register(GoralkiMod.SHOP_MENU.get(), ShopScreen::new));
    }

    private static class DealerRenderer extends MobRenderer<GoralkiDealer, VillagerModel<GoralkiDealer>> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(GoralkiMod.MODID, "textures/entity/dealer.png");

        DealerRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new VillagerModel<>(ctx.bakeLayer(ModelLayers.WANDERING_TRADER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(GoralkiDealer entity) {
            return TEXTURE;
        }
    }

    private static class GuardRenderer extends HumanoidMobRenderer<BankGuard, HumanoidModel<BankGuard>> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(GoralkiMod.MODID, "textures/entity/bank_guard.png");

        GuardRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(BankGuard entity) {
            return TEXTURE;
        }
    }
}
