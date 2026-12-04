package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;
import vazkii.botania.api.state.BotaniaStateProps;
import vazkii.botania.api.state.enums.AltarVariant;
import vazkii.botania.api.state.enums.LivingRockVariant;
import vazkii.botania.api.state.enums.LivingWoodVariant;
import vazkii.botania.api.state.enums.PoolVariant;
import vazkii.botania.common.block.ModBlocks;
import vazkii.botania.common.item.ModItems;
import vazkii.botania.common.item.block.ItemBlockSpecialFlower;

import java.util.Arrays;
import java.util.function.Supplier;

/**
 * Crafting-table recipes for every machine.
 *
 * <p>They are code rather than JSON for two reasons:
 * <ul>
 *   <li>Botania's item metadata is not stable across versions, and a flower's species is
 *       not the damage value at all but the {@code "type"} NBT tag
 *       ({@code ItemBlockSpecialFlower.ofType}). A recipe JSON can only say
 *       {@code "item": "botania:specialflower"}, which matches every flower.</li>
 *   <li>Botania's block variants (glimmering livingwood, fabulous pool, diluted pool) are
 *       reached through {@code BotaniaStateProps} properties. Resolving them through
 *       {@code getMetaFromState} keeps the recipe correct even if the ordinal ever moves,
 *       instead of hard-coding a damage value.</li>
 * </ul>
 *
 * <p>Ingredient lists follow the upstream 1.15.2 data files
 * ({@code data/botanicalmachinery/recipes/*.json}) one to one; only the item references
 * are translated to the 1.12.2 equivalents.
 */
@Mod.EventBusSubscriber(modid = BotanicalMachineryReborn.MODID)
public final class ModCrafting {

    /** Botania's "bergamute" (消音柑) flower id, as used by {@code ItemBlockSpecialFlower.ofType}. */
    private static final String FLOWER_BERGAMUTE = "bergamute";

    /** {@code ModItems.manaResource} metadata, read from Botania's own name table. */
    private static final int META_MANASTEEL = 0;
    private static final int META_MANA_PEARL = 1;
    private static final int META_MANA_DIAMOND = 2;
    private static final int META_ELEMENTIUM = 7;
    private static final int META_DRAGONSTONE = 9;
    private static final int META_GAIA_INGOT = 14;

    /** {@code ModItems.rune} metadata: 0-3 elements, 4-7 seasons, 8 mana, 9-15 the seven sins. */
    private static final int RUNE_FIRST_SIN = 9;
    private static final int RUNE_SIN_COUNT = 7;

    private ModCrafting() {
    }

    @SubscribeEvent
    public static void onRegisterRecipes(RegistryEvent.Register<IRecipe> event) {
        register(event, LibNames.MECHANICAL_DAISY, ModCrafting::mechanicalDaisy);
        register(event, LibNames.MECHANICAL_MANA_POOL, ModCrafting::mechanicalManaPool);
        register(event, LibNames.MECHANICAL_RUNIC_ALTAR, ModCrafting::mechanicalRunicAltar);
        register(event, LibNames.MECHANICAL_BREWERY, ModCrafting::mechanicalBrewery);
        register(event, LibNames.MECHANICAL_APOTHECARY, ModCrafting::mechanicalApothecary);
        register(event, LibNames.INDUSTRIAL_AGGLOMERATION_FACTORY, ModCrafting::industrialAgglomerationFactory);
        register(event, LibNames.ALFHEIM_MARKET, ModCrafting::alfheimMarket);
        register(event, LibNames.MANA_BATTERY, ModCrafting::manaBattery);

        // Reverse integration: a mana emerald can stand in for Botania's own ingredients.
        register(event, "mana_tablet", ModCrafting::manaTablet);
        register(event, "botania_runic_altar", ModCrafting::botaniaRunicAltar);
    }

    // --- the eight machines --------------------------------------------------

    /** Upstream {@code mechanical_daisy.json}: floating pure daisy on two elementium blocks. */
    private static Object[] mechanicalDaisy() {
        return new Object[]{
                new ItemStack(Registration.MECHANICAL_DAISY),
                " d ",
                "eae",
                'd', new IngredientNbtMatch(floatingFlower(FLOWER_BERGAMUTE)),
                'e', elementiumBlock(),
                'a', new ItemStack(ModItems.auraRingGreater)
        };
    }

    private static Object[] mechanicalManaPool() {
        return frame(Registration.MECHANICAL_MANA_POOL,
                variant(ModBlocks.pool, BotaniaStateProps.POOL_VARIANT, PoolVariant.FABULOUS),
                new ItemStack(ModBlocks.alchemyCatalyst),
                variant(ModBlocks.pool, BotaniaStateProps.POOL_VARIANT, PoolVariant.DILUTED),
                new ItemStack(ModBlocks.conjurationCatalyst));
    }

    private static Object[] mechanicalRunicAltar() {
        Ingredient runes = anySinRune();
        return frame(Registration.MECHANICAL_RUNIC_ALTAR,
                new ItemStack(ModBlocks.runeAltar),
                runes, runes, runes);
    }

    private static Object[] mechanicalBrewery() {
        return frame(Registration.MECHANICAL_BREWERY,
                new ItemStack(ModBlocks.brewery),
                new ItemStack(ModItems.brewFlask),
                new ItemStack(Items.BLAZE_ROD),
                new ItemStack(ModItems.brewFlask));
    }

    private static Object[] mechanicalApothecary() {
        Ingredient petals = anyPetal();
        return frame(Registration.MECHANICAL_APOTHECARY,
                variant(ModBlocks.altar, BotaniaStateProps.ALTAR_VARIANT, AltarVariant.DEFAULT),
                petals, petals, petals);
    }

    private static Object[] industrialAgglomerationFactory() {
        return frame(Registration.INDUSTRIAL_AGGLOMERATION_FACTORY,
                new ItemStack(ModBlocks.terraPlate),
                manaResource(META_MANA_DIAMOND),
                manaResource(META_MANASTEEL),
                manaResource(META_MANA_PEARL));
    }

    private static Object[] alfheimMarket() {
        return frame(Registration.ALFHEIM_MARKET,
                new ItemStack(ModBlocks.alfPortal),
                variant(ModBlocks.livingwood, BotaniaStateProps.LIVINGWOOD_VARIANT, LivingWoodVariant.GLIMMERING),
                new ItemStack(ModBlocks.dreamwood),
                variant(ModBlocks.livingwood, BotaniaStateProps.LIVINGWOOD_VARIANT, LivingWoodVariant.GLIMMERING));
    }

    private static Object[] manaBattery() {
        return new Object[]{
                new ItemStack(Registration.MANA_BATTERY),
                "dgd",
                "grg",
                "dbd",
                'd', manaResource(META_DRAGONSTONE),
                'g', manaResource(META_GAIA_INGOT),
                'r', new ItemStack(ModItems.manaRingGreater),
                'b', new ItemStack(Registration.MANA_EMERALD_BLOCK)
        };
    }

    // --- Botania recipes that use the mana emerald --------------------------

    private static Object[] manaTablet() {
        return new Object[]{
                new ItemStack(ModItems.manaTablet),
                "SSS",
                "SPS",
                "SSS",
                'S', livingRock(),
                'P', new ItemStack(Registration.MANA_EMERALD)
        };
    }

    private static Object[] botaniaRunicAltar() {
        return new Object[]{
                new ItemStack(ModBlocks.runeAltar),
                "SSS",
                "SPS",
                'S', livingRock(),
                'P', new ItemStack(Registration.MANA_EMERALD)
        };
    }

    // --- helpers ------------------------------------------------------------

    /**
     * The shared {@code "eye" / "xaz" / "ese"} frame every machine uses: elementium ingots
     * in the corners, a greater band of aura in the middle and the machine's own core in
     * the bottom centre.
     */
    private static Object[] frame(Block result, ItemStack core, Object left, Object middle, Object right) {
        return new Object[]{
                new ItemStack(result),
                "eye",
                "xaz",
                "ese",
                'e', elementiumIngot(),
                'a', new ItemStack(ModItems.auraRingGreater),
                's', core,
                'x', left,
                'y', middle,
                'z', right
        };
    }

    private static void register(RegistryEvent.Register<IRecipe> event, String name, Supplier<Object[]> spec) {
        if (Registration.MECHANICAL_DAISY == null) {
            BotanicalMachineryReborn.logger.warn("Blocks are not registered; skipping recipe {}.", name);
            return;
        }
        try {
            Object[] parts = spec.get();
            ItemStack result = (ItemStack) parts[0];
            ShapedOreRecipe recipe = new ShapedOreRecipe(
                    new ResourceLocation(BotanicalMachineryReborn.MODID, name),
                    result,
                    Arrays.copyOfRange(parts, 1, parts.length));
            recipe.setRegistryName(new ResourceLocation(BotanicalMachineryReborn.MODID, name));
            event.getRegistry().register(recipe);
        } catch (Throwable t) {
            // A broken addon recipe must never take the whole game down at startup.
            BotanicalMachineryReborn.logger.error("Failed to register recipe {}.", name, t);
        }
    }

    private static ItemStack manaResource(int meta) {
        return new ItemStack(ModItems.manaResource, 1, meta);
    }

    private static ItemStack elementiumIngot() {
        return manaResource(META_ELEMENTIUM);
    }

    private static ItemStack elementiumBlock() {
        return variant(ModBlocks.storage, BotaniaStateProps.STORAGE_VARIANT,
                vazkii.botania.api.state.enums.StorageVariant.ELEMENTIUM);
    }

    private static ItemStack livingRock() {
        return variant(ModBlocks.livingrock, BotaniaStateProps.LIVINGROCK_VARIANT, LivingRockVariant.DEFAULT);
    }

    /**
     * Any of the 16 petals.
     *
     * <p>Has to be an {@code Ingredient}: {@code CraftingHelper.getIngredient(Object)} only
     * understands Ingredient / ItemStack / Item / Block / String, and returns null for an
     * {@code ItemStack[]} — which {@code parseShaped} turns into a hard
     * "Invalid shaped ore recipe" throw at registration time.
     */
    private static Ingredient anyPetal() {
        ItemStack[] out = new ItemStack[16];
        for (int i = 0; i < out.length; i++) {
            out[i] = new ItemStack(ModItems.petal, 1, i);
        }
        return Ingredient.fromStacks(out);
    }

    /** Any of the seven deadly sin runes (metas 9-15), same deal as {@link #anyPetal()}. */
    private static Ingredient anySinRune() {
        ItemStack[] out = new ItemStack[RUNE_SIN_COUNT];
        for (int i = 0; i < out.length; i++) {
            out[i] = new ItemStack(ModItems.rune, 1, RUNE_FIRST_SIN + i);
        }
        return Ingredient.fromStacks(out);
    }

    /** Resolves a block variant through its property, never through a hard-coded damage value. */
    private static <T extends Comparable<T>> ItemStack variant(Block block, IProperty<T> property, T value) {
        IBlockState state = block.getDefaultState().withProperty(property, value);
        return new ItemStack(Item.getItemFromBlock(block), 1, block.getMetaFromState(state));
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
}
