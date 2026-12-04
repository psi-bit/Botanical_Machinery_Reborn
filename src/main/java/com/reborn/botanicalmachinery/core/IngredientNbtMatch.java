package com.reborn.botanicalmachinery.core;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.crafting.IngredientNBT;

import javax.annotation.Nonnull;

/**
 * A crafting ingredient that also compares NBT.
 *
 * <p>Needed because in Botania 1.12.2 every special flower shares the same item id
 * and damage value ({@code botania:specialflower}, meta 0) — the species lives only
 * in the {@code "type"} NBT tag. Forge's plain {@code Ingredient.fromStacks} matches
 * on item + metadata only, so a vanilla ingredient would happily accept *any* flower
 * in that slot. {@code IngredientNBT} adds the NBT comparison; it only exposes a
 * protected constructor, hence this thin subclass.
 */
public final class IngredientNbtMatch extends IngredientNBT {

    public IngredientNbtMatch(@Nonnull ItemStack stack) {
        super(stack);
    }
}
