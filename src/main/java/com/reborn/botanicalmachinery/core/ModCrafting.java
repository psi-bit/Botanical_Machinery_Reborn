package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.ShapedOreRecipe;
import vazkii.botania.common.block.ModBlocks;
import vazkii.botania.common.item.ModItems;
import vazkii.botania.common.item.block.ItemBlockSpecialFlower;

/**
 * Crafting-table recipes.
 *
 * <p>Why this one is code and not JSON: in Botania 1.12.2 a flower's species is not
 * the damage value, it is the {@code "type"} NBT tag ({@code ItemBlockSpecialFlower.ofType}).
 * A recipe JSON can only say {@code "item": "botania:specialflower"}, which would match
 * every one of the 41 flowers. So the ingredient is built here with {@link IngredientNbtMatch},
 * which compares NBT as well.
 *
 * <p>Registered through {@code RegistryEvent.Register<IRecipe>} rather than a direct
 * {@code ForgeRegistries.RECIPES.register(...)}: this runs in the same phase that Forge
 * itself uses to inject the JSON recipes, so ordering is guaranteed.
 *
 * <p>Recipe mirrors upstream 1.15.2 ({@code mechanical_daisy.json}), only the flower is
 * the 1.12.2 equivalent of "floating pure daisy" — the port owner specified the floating
 * bergamute, which is also what the accepted design uses:
 * <pre>
 *  . D .
 *  E A E      D = floating bergamute, E = elementium block, A = greater band of aura
 * </pre>
 */
@Mod.EventBusSubscriber(modid = BotanicalMachineryReborn.MODID)
public final class ModCrafting {

    /** Botania's "bergamute" (消音柑) flower id, as used by {@code ItemBlockSpecialFlower.ofType}. */
    private static final String FLOWER_BERGAMUTE = "bergamute";

    /** {@code botania:storage} damage value of the elementium block (源质钢块). */
    private static final int STORAGE_ELEMENTIUM = 2;

    private ModCrafting() {
    }

    @SubscribeEvent
    public static void onRegisterRecipes(RegistryEvent.Register<IRecipe> event) {
        if (Registration.MECHANICAL_DAISY == null) {
            BotanicalMachineryReborn.logger.warn("Mechanical daisy is not registered; skipping its recipe.");
            return;
        }

        try {
            ItemStack bergamute = floatingFlower(FLOWER_BERGAMUTE);
            ItemStack elementium = elementiumBlock();

            if (bergamute.isEmpty() || elementium.isEmpty()) {
                BotanicalMachineryReborn.logger.warn(
                        "Could not resolve the mechanical daisy ingredients (bergamute={}, elementium={}); recipe skipped.",
                        !bergamute.isEmpty(), !elementium.isEmpty());
                return;
            }

            ShapedOreRecipe recipe = new ShapedOreRecipe(
                    new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_DAISY),
                    new ItemStack(Registration.MECHANICAL_DAISY),
                    " d ",
                    "eae",
                    'd', new IngredientNbtMatch(bergamute),
                    'e', elementium,
                    'a', new ItemStack(ModItems.auraRingGreater));

            recipe.setRegistryName(new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_DAISY));
            event.getRegistry().register(recipe);

            BotanicalMachineryReborn.logger.info("Registered the mechanical daisy crafting recipe.");
        } catch (Throwable t) {
            // A broken addon recipe must never take the whole game down at startup.
            BotanicalMachineryReborn.logger.error("Failed to register the mechanical daisy recipe.", t);
        }
    }

    /**
     * Builds the stack for a floating Botania flower.
     *
     * <p>{@code ofType} gives the *ground* flower with the right {@code type} tag on the
     * item that carries it ({@code botania:specialflower}); the floating variant uses the
     * very same tag on {@code botania:floatingspecialflower}, so copying the tag across is
     * exactly how Botania itself builds these stacks.
     */
    private static ItemStack floatingFlower(String type) {
        ItemStack template = ItemBlockSpecialFlower.ofType(type);
        ItemStack floating = new ItemStack(ModBlocks.floatingSpecialFlower, 1, template.getMetadata());
        if (template.hasTagCompound()) {
            floating.setTagCompound(template.getTagCompound().copy());
        }
        return floating;
    }

    private static ItemStack elementiumBlock() {
        Block storage = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("botania", "storage"));
        if (storage == null || storage == Blocks.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(storage, 1, STORAGE_ELEMENTIUM);
    }
}
