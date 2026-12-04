package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory;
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
 * GUI for the industrial agglomeration factory: 176x195.
 *
 * <p>The progress indicator is the vertical energy column between the input slot and the
 * three ingredient slots; the "filled" copy sits at {@code (176, 0)} of the panel texture and
 * is blitted bottom-up, exactly like the original screen. The mana gauge on the right is the
 * original {@code misc/mana_bar.png}.
 */
@SideOnly(Side.CLIENT)
public class GuiIndustrialAgglomerationFactory extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/industrial_agglomeration_factory.png");

    /** Energy column baked into the panel; also the JEI recipe hotspot. */
    public static final int ARROW_X = 73;
    public static final int ARROW_Y = 51;
    public static final int ARROW_W = 30;
    public static final int ARROW_H = 25;

    /** Bottom edge the fill column grows up from. */
    private static final int COLUMN_BOTTOM = 76;

    private static final int MANA_X = 8;
    private static final int MANA_Y = 100;
    private static final int MANA_W = 160;
    private static final int MANA_H = 5;

    private final ContainerIndustrialAgglomerationFactory container;

    public GuiIndustrialAgglomerationFactory(ContainerIndustrialAgglomerationFactory container,
                                             InventoryPlayer playerInventory) {
        super(container);
        this.container = container;
        this.xSize = 176;
        this.ySize = 195;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        TileIndustrialAgglomerationFactory tile = this.container.getTile();

        float progress = Math.min(1.0F, tile.getProgress() / (float) Math.max(1, tile.getMaxProgress()));
        int height = Math.round(ARROW_H * progress);
        if (height > 0) {
            // Bottom-anchored slice of the filled column at (176, 0).
            this.mc.getTextureManager().bindTexture(TEXTURE);
            this.drawTexturedModalRect(this.guiLeft + ARROW_X, this.guiTop + COLUMN_BOTTOM - height,
                    176, ARROW_H - height, ARROW_W, height);
        }

        GuiManaBar.draw(this.guiLeft + MANA_X, this.guiTop + MANA_Y, MANA_W, MANA_H,
                tile.getMana(), tile.getManaCap());
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        TileIndustrialAgglomerationFactory tile = this.container.getTile();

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
        String title = I18n.translateToLocal("tile.botanicalmachinery.industrial_agglomeration_factory.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"), 8, this.ySize - 96 + 2, 4210752);
    }
}
