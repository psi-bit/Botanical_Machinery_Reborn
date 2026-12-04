package com.reborn.botanicalmachinery.core;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import vazkii.botania.api.BotaniaAPI;

/**
 * Botania-side recipes that only exist in code (Botania 1.12.2 keeps mana infusion
 * in {@code BotaniaAPI.manaInfusionRecipes}, it is not a JSON recipe type).
 *
 * <p>Values from the wiki page reproduced by the project owner:
 * <ul>
 *   <li>emerald -> mana emerald: 8000 mana</li>
 *   <li>emerald block -> mana emerald block: 72000 mana</li>
 * </ul>
 *
 * <p>Both also work in the mechanical mana pool once that machine has its logic;
 * the recipe list is shared, so nothing else has to be registered for it.
 */
public final class ModRecipes {

    private ModRecipes() {
    }

    public static void registerBotaniaRecipes() {
        BotaniaAPI.registerManaInfusionRecipe(
                new ItemStack(Registration.MANA_EMERALD),
                new ItemStack(Items.EMERALD),
                8000);

        BotaniaAPI.registerManaInfusionRecipe(
                new ItemStack(Registration.MANA_EMERALD_BLOCK),
                new ItemStack(Blocks.EMERALD_BLOCK),
                72000);
    }
}
