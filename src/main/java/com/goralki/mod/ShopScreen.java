package com.goralki.mod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Client screen of the shop machine (owner only). */
public class ShopScreen extends AbstractContainerScreen<ShopMenu> {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(GoralkiMod.MODID, "textures/gui/shop_machine.png");
    private static final String[] LABELS = {"-10", "-1", "+1", "+10"};
    private Button collect;

    public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < LABELS.length; i++) {
            int id = i;
            addRenderableWidget(Button.builder(Component.literal(LABELS[i]), b -> press(id))
                    .bounds(leftPos + 68 + i * 25, topPos + 29, 24, 14).build());
        }
        collect = addRenderableWidget(Button.builder(Component.translatable("gui.goralki.shop.collect"), b -> press(ShopMenu.COLLECT))
                .bounds(leftPos + 68, topPos + 59, 99, 14).build());
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        collect.active = menu.earnings() > 0;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(font, Component.translatable("gui.goralki.shop.price", menu.price()), 69, 19, 0x404040, false);
        g.drawString(font, Component.translatable("gui.goralki.shop.earnings", menu.earnings()), 69, 48, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
