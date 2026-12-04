package com.reborn.botanicalmachinery.client;

import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalDaisy;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * GUI for the mechanical daisy.
 *
 * <p>Port of upstream {@code ScreenMechanicalDaisy}: 176x166 texture, the ring of
 * eight slots, and the pure daisy flower drawn at (12, 16) at 48x48 — upstream
 * blits it from the block atlas because the GUI texture leaves that area blank.
 */
@SideOnly(Side.CLIENT)
public class GuiMechanicalDaisy extends GuiContainer {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("botanicalmachinery", "textures/gui/mechanical_daisy.png");

    /** Same sprite upstream uses: the pure daisy flower block texture. */
    private static final ResourceLocation FLOWER =
            new ResourceLocation("botania", "blocks/flower_misc_pure_daisy");

    public GuiMechanicalDaisy(ContainerMechanicalDaisy container, InventoryPlayer playerInventory) {
        super(container);
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        // The flower is not baked into the GUI texture (upstream draws it from the
        // block atlas), so do the same here and scale it up to 48x48.
        TextureAtlasSprite sprite = this.mc.getTextureMapBlocks().getAtlasSprite(FLOWER.toString());
        this.mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableBlend();
        this.drawTexturedModalRect(this.guiLeft + 12, this.guiTop + 16, sprite, 48, 48);
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * 1.12.2 quirk: {@code GuiContainer#drawScreen} never calls
     * {@code renderHoveredToolTip} itself — every vanilla GUI (GuiChest,
     * GuiInventory, ...) overrides drawScreen and calls it explicitly. Without
     * this the GUI shows slots but hovering an item yields no tooltip at all.
     */
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.translateToLocal("tile.botanicalmachinery.mechanical_daisy.name");
        this.fontRenderer.drawString(title,
                this.xSize / 2 - this.fontRenderer.getStringWidth(title) / 2, 6, 4210752);
        this.fontRenderer.drawString(I18n.translateToLocal("container.inventory"),
                8, this.ySize - 96 + 2, 4210752);
    }
}
