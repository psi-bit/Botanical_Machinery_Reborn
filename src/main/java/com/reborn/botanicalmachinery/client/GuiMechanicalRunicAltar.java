package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalRunicAltar;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalRunicAltar;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI for the mechanical runic altar: 4x4 ingredient grid on the left, 4x4 output grid on
 * the right, the arrow between them and the mana gauge on the right.
 *
 * <p>Nothing decorative is painted by hand here: the empty arrow is part of the panel and
 * its filled counterpart lives at {@code (xSize, 0)} in the same texture. Blitting a slice of
 * that copy over the arrow is how the original 1.15.2 screen shows progress — and it is why
 * there is only ever one arrow on screen.
 */
@SideOnly(Side.CLIENT)
public class GuiMechanicalRunicAltar extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/mechanical_runic_altar.png");

    /** Arrow baked into the panel; also the JEI recipe hotspot. */
    public static final int ARROW_X = 87;
    public static final int ARROW_Y = 64;
    public static final int ARROW_W = 22;
    public static final int ARROW_H = 16;

    private static final int MANA_X = 8;
    private static final int MANA_Y = 96;
    private static final int MANA_W = 200;
    private static final int MANA_H = 5;

    private final ContainerMechanicalRunicAltar container;

    public GuiMechanicalRunicAltar(ContainerMechanicalRunicAltar container, InventoryPlayer playerInventory) {
        super(container);
        this.container = container;
        this.xSize = 216;
        this.ySize = 195;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        TileMechanicalRunicAltar tile = this.container.getTile();

        // Filled arrow: the same 22x16 rectangle, taken from the copy at (xSize, 0).
        float progress = Math.min(1.0F, tile.getProgress() / (float) Math.max(1, tile.getMaxProgress()));
        int width = Math.round(ARROW_W * progress);
        if (width > 0) {
            this.mc.getTextureManager().bindTexture(TEXTURE);
            this.drawTexturedModalRect(this.guiLeft + ARROW_X, this.guiTop + ARROW_Y,
                    this.xSize, 0, width, ARROW_H);
        }

        GuiManaBar.draw(this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H,
                tile.getMana(), tile.getManaCap());
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        TileMechanicalRunicAltar tile = this.container.getTile();
        if (GuiManaBar.isMouseOver(mouseX, mouseY, this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H)) {
            this.drawHoveringText(java.util.Collections.singletonList(
                    String.format("%,d / %,d mana", tile.getMana(), tile.getManaCap())), mouseX, mouseY);
        } else if (tile.getProgress() > 0
                && mouseX >= this.guiLeft + ARROW_X && mouseX < this.guiLeft + ARROW_X + ARROW_W
                && mouseY >= this.guiTop + ARROW_Y && mouseY < this.guiTop + ARROW_Y + ARROW_H) {
            List<String> lines = new ArrayList<>();
            lines.add(Math.round(100.0F * tile.getProgress() / Math.max(1, tile.getMaxProgress())) + "%");
            if (tile.isOutputBlocked()) {
                lines.add(I18n.translateToLocal("gui.botanicalmachinery.output_blocked"));
            }
            this.drawHoveringText(lines, mouseX, mouseY);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.translateToLocal("tile.botanicalmachinery.mechanical_runic_altar.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"),
                28, this.ySize - 96 + 2, 4210752);
    }
}
