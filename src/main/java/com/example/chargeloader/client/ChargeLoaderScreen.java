package com.example.chargeloader.client;

import com.example.chargeloader.ChargeLoaderMod;
import com.example.chargeloader.menu.ChargeLoaderMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class ChargeLoaderScreen extends AbstractContainerScreen<ChargeLoaderMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChargeLoaderMod.MOD_ID, "textures/gui/charge_loader.png");

    public ChargeLoaderScreen(ChargeLoaderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 104;
    }

    @Override
    protected void init() {
        super.init();
        addButton("-8", ChargeLoaderMenu.BTN_MINUS_8, 10);
        addButton("-1", ChargeLoaderMenu.BTN_MINUS_1, 50);
        addButton("+1", ChargeLoaderMenu.BTN_PLUS_1, 90);
        addButton("+8", ChargeLoaderMenu.BTN_PLUS_8, 130);
    }

    private void addButton(String label, int id, int x) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
            }
        }).bounds(this.leftPos + x, this.topPos + 32, 36, 16).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        int fill = (int) (154 * (this.menu.getPercent() / 100.0f));
        if (fill > 0) g.blit(TEXTURE, this.leftPos + 11, this.topPos + 54, 0, 190, fill, 4);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 5, 0xFFFFFF, true);
        g.drawString(this.font, Component.translatable("gui.chargeloader.charges", this.menu.getTarget()),
                10, 21, 0x303038, false);

        Component info;
        if (this.menu.getRpm() > 0) {
            String eta = String.format("%.1f", this.menu.getEtaTenths() / 10.0);
            info = Component.translatable("gui.chargeloader.info", this.menu.getRpm(), eta);
        } else {
            info = Component.translatable("gui.chargeloader.info_idle");
        }
        g.drawString(this.font, info, 10, 64, 0x505862, false);

        Component status = Component.translatable(this.menu.getStatus().translationKey());
        g.drawWordWrap(this.font, status, 14, 79, 148, 0x2a2a30);
    }
}
