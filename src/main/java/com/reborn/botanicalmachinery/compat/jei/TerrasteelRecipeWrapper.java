package com.reborn.botanicalmachinery.compat.jei;

import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The single Terrasteel recipe: one Manasteel Ingot, one Mana Pearl, one Mana Diamond. */
public class TerrasteelRecipeWrapper implements IRecipeWrapper {

    private final List<ItemStack> inputs = new ArrayList<>();
    private final ItemStack output;

    public TerrasteelRecipeWrapper(ItemStack manasteel, ItemStack pearl, ItemStack diamond, ItemStack output) {
        this.inputs.add(manasteel);
        this.inputs.add(pearl);
        this.inputs.add(diamond);
        this.output = output;
    }

    public List<ItemStack> getInputs() {
        return this.inputs;
    }

    public ItemStack getOutput() {
        return this.output;
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        ingredients.setInputs(ItemStack.class, this.inputs);
        ingredients.setOutput(ItemStack.class, this.output);
    }
}
