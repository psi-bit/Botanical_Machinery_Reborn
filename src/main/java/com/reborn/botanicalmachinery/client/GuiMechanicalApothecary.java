package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalApothecary;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalApothecary;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GUI for the mechanical apothecary: 4x4 petal grid on the left, the seed slot in the
 * middle, the 2x2 output grid on the right and the water gauge at the right edge.
 *
 * <p>Everything drawn here comes from the panel texture: the arrow is baked in (its filled
 * copy sits at {@code (xSize, 0)}) and the water gauge is the striped column at
 * {@code (162, 15)}. The gauge is filled cell by cell from {@code apothecary_water.png},
 * clipped to its 17x81 interior so the frame and the segment lines stay visible.
 */
@SideOnly(Side.CLIENT)
public class GuiMechanicalApothecary extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/mechanical_apothecary.png");

    /** 17x81 striped blue fill that matches the gauge's own stripe phase. */
    private static final ResourceLocation WATER_SPRITE =
            new ResourceLocation("botanicalmachinery", "textures/gui/apothecary_water.png");
    private static final int WATER_SPRITE_HEIGHT = 81;

    /** Arrow baked into the panel; also the JEI recipe hotspot. */
    public static final int ARROW_X = 87;
    public static final int ARROW_Y = 64;
    public static final int ARROW_W = 22;
    public static final int ARROW_H = 16;

    /** Interior of the water gauge: 17 px wide, 81 px tall, 1 px inside the frame. */
    private static final int WATER_X = 163;
    private static final int WATER_TOP = 16;
    private static final int WATER_BOTTOM = 97;
    private static final int WATER_W = 17;

    private static final int WATER_HOVER_X = 162;
    private static final int WATER_HOVER_Y = 15;
    private static final int WATER_HOVER_W = 19;
    private static final int WATER_HOVER_H = 83;

    /** Cell height of the striped gauge; the fill snaps to whole cells. */
    private static final int WATER_CELL = 2;

    /** Seed slot, from {@code ContainerMechanicalApothecary}. */
    private static final int SEED_SLOT_X = 90;
    private static final int SEED_SLOT_Y = 43;

    private static boolean waterLogged;

    private final ContainerMechanicalApothecary container;

    public GuiMechanicalApothecary(ContainerMechanicalApothecary container, InventoryPlayer playerInventory) {
        super(container);
        this.container = container;
        this.xSize = 196;
        this.ySize = 195;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        // Order matters. The seed hint renders an item, and 1.12.2's item renderer leaves a
        // transform behind, which throws off every immediate-mode rect drawn afterwards
        // (that is what used to push the water column out of the gauge). Everything that
        // uses drawRect therefore runs first, and the hint goes last inside a push/pop.
        this.drawWater();
        this.drawProgress();
        this.drawSeedHint();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Vanilla seed standing in for "put a seed here", same hint as the original screen. */
    private void drawSeedHint() {
        TileMechanicalApothecary tile = this.container.getTile();
        if (!tile.getInventory().getStackInSlot(TileMechanicalApothecary.SLOT_EXTRA).isEmpty()) {
            return;
        }
        GlStateManager.pushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.WHEAT_SEEDS),
                this.guiLeft + SEED_SLOT_X, this.guiTop + SEED_SLOT_Y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawWater() {
        TileMechanicalApothecary tile = this.container.getTile();
        int height = WATER_BOTTOM - WATER_TOP;
        float pct = Math.min(1.0F, tile.getWater() / (float) Math.max(1, tile.getWaterCapacity()));
        int filled = Math.round(height * pct);
        // Snap to whole gauge cells so the level rises one stripe at a time (a full tank
        // still fills the last odd row).
        if (filled < height) {
            filled -= filled % WATER_CELL;
        }
        if (filled <= 0) {
            return;
        }
        // Drawn as a texture slice instead of a coloured rectangle: the background layer of
        // a GuiContainer is not translated, so the panel-relative constants need guiLeft /
        // guiTop, and a blit uses exactly the same path as the panel itself.
        this.mc.getTextureManager().bindTexture(WATER_SPRITE);
        Gui.drawModalRectWithCustomSizedTexture(this.guiLeft + WATER_X,
                this.guiTop + WATER_BOTTOM - filled,
                0.0F, WATER_SPRITE_HEIGHT - filled,
                WATER_W, filled, WATER_W, WATER_SPRITE_HEIGHT);

        if (!waterLogged) {
            waterLogged = true;
            com.reborn.botanicalmachinery.BotanicalMachineryReborn.logger.info(
                    "apothecary water gauge: guiLeft={} guiTop={} water={}/{} filled={} drawAt=({},{})",
                    this.guiLeft, this.guiTop, tile.getWater(), tile.getWaterCapacity(), filled,
                    this.guiLeft + WATER_X, this.guiTop + WATER_BOTTOM - filled);
        }
    }

    private void drawProgress() {
        TileMechanicalApothecary tile = this.container.getTile();
        float progress = Math.min(1.0F, tile.getProgress() / (float) Math.max(1, tile.getMaxProgress()));
        int width = Math.round(ARROW_W * progress);
        if (width <= 0) {
            return;
        }
        // The filled arrow lives at (xSize, 0) of this very texture.
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft + ARROW_X, this.guiTop + ARROW_Y,
                this.xSize, 0, width, ARROW_H);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        TileMechanicalApothecary tile = this.container.getTile();

        if (mouseX >= this.guiLeft + WATER_HOVER_X && mouseX < this.guiLeft + WATER_HOVER_X + WATER_HOVER_W
                && mouseY >= this.guiTop + WATER_HOVER_Y && mouseY < this.guiTop + WATER_HOVER_Y + WATER_HOVER_H) {
            this.drawHoveringText(Collections.singletonList(
                    String.format("%,d / %,d mB", tile.getWater(), tile.getWaterCapacity())), mouseX, mouseY);
            return;
        }

        boolean overSeedSlot = mouseX >= this.guiLeft + SEED_SLOT_X - 1 && mouseX < this.guiLeft + SEED_SLOT_X + 17
                && mouseY >= this.guiTop + SEED_SLOT_Y - 1 && mouseY < this.guiTop + SEED_SLOT_Y + 17;
        if (overSeedSlot && tile.getInventory().getStackInSlot(TileMechanicalApothecary.SLOT_EXTRA).isEmpty()) {
            this.drawHoveringText(Collections.singletonList(
                    I18n.translateToLocal("gui.botanicalmachinery.seed_slot")), mouseX, mouseY);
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
        String title = I18n.translateToLocal("tile.botanicalmachinery.mechanical_apothecary.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"), 18, this.ySize - 96 + 2, 4210752);
    }
}
