package com.reborn.botanicalmachinery.core;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Helpers for the "recipe input" objects Botania puts in its recipe lists.
 *
 * <p>Botania's recipes store inputs as {@code Object}: an {@link ItemStack}, an
 * {@link Ingredient}, an {@link Item}, or an ore dictionary {@link String}. Every machine
 * in this mod has to answer two questions with them: "does this stack satisfy that
 * ingredient" and "which slots feed this recipe".
 */
public final class RecipeInput {

    private RecipeInput() {
    }

    public static boolean matches(@Nullable Object input, ItemStack stack) {
        if (input == null || stack.isEmpty()) {
            return false;
        }
        if (input instanceof ItemStack) {
            return OreDictionary.itemMatches((ItemStack) input, stack, false);
        }
        if (input instanceof Ingredient) {
            return ((Ingredient) input).apply(stack);
        }
        if (input instanceof Item) {
            return stack.getItem() == input;
        }
        if (input instanceof String) {
            for (ItemStack ore : OreDictionary.getOres((String) input, false)) {
                if (OreDictionary.itemMatches(ore, stack, false)) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    /**
     * Assigns every recipe input to a distinct slot in {@code [from, to)}.
     *
     * @return the slot index feeding each input, or {@code null} when the recipe cannot be
     *         satisfied by the current contents.
     */
    @Nullable
    public static int[] assignSlots(List<Object> inputs, IItemHandler handler, int from, int to) {
        int size = to - from;
        if (inputs.isEmpty() || inputs.size() > size) {
            return null;
        }
        boolean[] used = new boolean[size];
        int[] slots = new int[inputs.size()];

        for (int i = 0; i < inputs.size(); i++) {
            Object ingredient = inputs.get(i);
            int found = -1;
            for (int j = 0; j < size; j++) {
                if (used[j]) {
                    continue;
                }
                if (matches(ingredient, handler.getStackInSlot(from + j))) {
                    found = j;
                    break;
                }
            }
            if (found < 0) {
                return null;
            }
            used[found] = true;
            slots[i] = from + found;
        }
        return slots;
    }

    /** True when at least one input of the recipe matches the given stack. */
    public static boolean isPartOfAnyRecipe(ItemStack stack, Iterable<? extends List<Object>> recipes) {
        if (stack.isEmpty()) {
            return false;
        }
        for (List<Object> inputs : recipes) {
            for (Object input : inputs) {
                if (matches(input, stack)) {
                    return true;
                }
            }
        }
        return false;
    }
}
