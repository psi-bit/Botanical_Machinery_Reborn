package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalBrewery;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalBrewery;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GUI for the mechanical brewery: 176x192, container in the middle, six ingredients around,
 * the arrow and the mana gauge taken from the original textures.
 */
@SideOnly(Side.CLIENT)
public class GuiMechanicalBrewery extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/mechanical_brewery.png");

    /** Arrow baked into the panel; also the JEI recipe hotspot. */
    public static final int ARROW_X = 96;
    public static final int ARROW_Y = 48;
    public static final int ARROW_W = 22;
    public static final int ARROW_H = 16;

    private static final int MANA_X = 8;
    private static final int MANA_Y = 98;
    private static final int MANA_W = 160;
    private static final int MANA_H = 4;

    private final ContainerMechanicalBrewery container;

    public GuiMechanicalBrewery(ContainerMechanicalBrewery container, InventoryPlayer playerInventory) {
        super(container);
        this.container = container;
        this.xSize = 176;
        this.ySize = 192;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        TileMechanicalBrewery tile = this.container.getTile();

        float progress = Math.min(1.0F, tile.getProgress() / (float) Math.max(1, tile.getMaxProgress()));
        int width = Math.round(ARROW_W * progress);
        if (width > 0) {
            // Filled arrow copy at (176, 0) of the same texture.
            this.mc.getTextureManager().bindTexture(TEXTURE);
            this.drawTexturedModalRect(this.guiLeft + ARROW_X, this.guiTop + ARROW_Y,
                    176, 0, width, ARROW_H);
        }

        GuiManaBar.draw(this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H,
                tile.getMana(), tile.getManaCap());
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        TileMechanicalBrewery tile = this.container.getTile();

        if (GuiManaBar.isMouseOver(mouseX, mouseY, this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H)) {
            this.drawHoveringText(Collections.singletonList(
                    String.format("%,d / %,d mana", tile.getMana(), tile.getManaCap())), mouseX, mouseY);
            return;
        }

        if (tile.getProgress() > 0
                && mouseX >= this.guiLeft + ARROW_X && mouseX < this.guiLeft + ARROW_X + ARROW_W
                && mouseY >= this.guiTop + ARROW_Y && mouseY < this.guiTop + ARROW_Y + ARROW_H) {
            List<String> lines = new ArrayList<>();
            lines.add(tile.getProgress() + " / " + tile.getMaxProgress());
            if (tile.isOutputBlocked()) {
                lines.add(I18n.translateToLocal("gui.botanicalmachinery.output_blocked"));
            }
            this.drawHoveringText(lines, mouseX, mouseY);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.translateToLocal("tile.botanicalmachinery.mechanical_brewery.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"), 8, this.ySize - 96 + 2, 4210752);
    }
}
