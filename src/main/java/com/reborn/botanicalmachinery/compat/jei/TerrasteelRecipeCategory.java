package com.reborn.botanicalmachinery.compat.jei;

import com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nonnull;

/**
 * JEI page for the industrial agglomeration factory.
 *
 * <p>Botania has no JEI category for the Terrestrial Agglomeration Plate (it is not a
 * recipe table), so this mod draws its own minimal page: three ingredients, the result and
 * the mana cost. It is what the arrow inside the factory GUI opens.
 */
public class TerrasteelRecipeCategory implements IRecipeCategory<TerrasteelRecipeWrapper> {

    public static final String UID = "botanicalmachinery.terrasteel";

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("botanicalmachinery", "textures/gui/jei_terrasteel.png");
    private static final ResourceLocation ARROW =
            new ResourceLocation("botanicalmachinery", "textures/gui/arrow.png");

    private final IDrawable background;
    private final IDrawable arrow;
    private final IDrawable icon;
    private final String title;

    public TerrasteelRecipeCategory(IGuiHelper helper) {
        this.background = helper.createDrawable(BACKGROUND, 0, 0, 116, 54);
        this.arrow = helper.createDrawable(ARROW, 0, 0, 16, 12);
        ItemStack result = TileIndustrialAgglomerationFactory.terrasteel();
        this.icon = helper.createDrawableIngredient(result.isEmpty()
                ? new ItemStack(com.reborn.botanicalmachinery.core.Registration.INDUSTRIAL_AGGLOMERATION_FACTORY)
                : result);
        this.title = net.minecraft.util.text.translation.I18n.translateToLocal(
                "tile.botanicalmachinery.industrial_agglomeration_factory.name");
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return this.title;
    }

    @Override
    public String getModName() {
        return "Botanical Machinery: Reborn";
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void drawExtras(@Nonnull Minecraft minecraft) {
        this.arrow.draw(minecraft, 68, 21);
        String cost = String.format("%,d mana", TileIndustrialAgglomerationFactory.MANA_PER_CRAFT);
        minecraft.fontRenderer.drawString(cost, 4, 40, 0x404040);
        String time = "5s";
        minecraft.fontRenderer.drawString(time, 100, 40, 0x404040);
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayout recipeLayout, @Nonnull TerrasteelRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = recipeLayout.getItemStacks();
        stacks.init(0, true, 6, 18);
        stacks.init(1, true, 26, 18);
        stacks.init(2, true, 46, 18);
        stacks.init(3, false, 88, 18);
        stacks.set(ingredients);
    }
}
