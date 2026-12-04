package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalManaPool;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalManaPool;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;

/**
 * GUI for the mechanical mana pool: catalyst slot (lower left), input (upper left),
 * output (right) and the original vertical mana gauge on the right.
 *
 * <p>The arrow between input and output is part of the panel texture, so nothing is drawn
 * there; the same rectangle is what JEI turns into a recipe hotspot.
 */
@SideOnly(Side.CLIENT)
public class GuiMechanicalManaPool extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/mechanical_mana_pool.png");

    /** The arrow baked into the texture, used by JEI for the recipe click area. */
    public static final int ARROW_X = 77;
    public static final int ARROW_Y = 36;
    public static final int ARROW_W = 22;
    public static final int ARROW_H = 16;

    private static final int MANA_X = 8;
    private static final int MANA_Y = 70;
    private static final int MANA_W = 160;
    private static final int MANA_H = 5;

    private final ContainerMechanicalManaPool container;

    public GuiMechanicalManaPool(ContainerMechanicalManaPool container, InventoryPlayer playerInventory) {
        super(container);
        this.container = container;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        TileMechanicalManaPool tile = this.container.getTile();
        GuiManaBar.draw(this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H,
                tile.getMana(), tile.getManaCap());
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        if (GuiManaBar.isMouseOver(mouseX, mouseY, this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H)) {
            TileMechanicalManaPool tile = this.container.getTile();
            this.drawHoveringText(Collections.singletonList(
                    String.format("%,d / %,d mana", tile.getMana(), tile.getManaCap())), mouseX, mouseY);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.translateToLocal("tile.botanicalmachinery.mechanical_mana_pool.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"),
                8, this.ySize - 96 + 2, 4210752);
    }
}
