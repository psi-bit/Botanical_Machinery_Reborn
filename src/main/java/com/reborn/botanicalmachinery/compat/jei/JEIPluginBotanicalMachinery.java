package com.reborn.botanicalmachinery.compat.jei;

import com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.client.GuiAlfheimMarket;
import com.reborn.botanicalmachinery.client.GuiIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.client.GuiMechanicalApothecary;
import com.reborn.botanicalmachinery.client.GuiMechanicalBrewery;
import com.reborn.botanicalmachinery.client.GuiMechanicalManaPool;
import com.reborn.botanicalmachinery.client.GuiMechanicalRunicAltar;
import com.reborn.botanicalmachinery.core.Registration;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.recipe.IRecipeHandler;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import java.util.Collections;

/**
 * JEI integration for the mechanical machines.
 *
 * <p>Every machine runs an existing Botania recipe table, so no new category is created —
 * instead each block is registered as a <em>catalyst</em> of the matching Botania category
 * and its GUI arrow becomes an {@code addRecipeClickArea} hotspot. That pair covers both
 * halves of the requirement: the block appears in the catalyst strip of the recipe page
 * and clicking the arrow inside the machine opens that page.
 *
 * <p>The one exception is the industrial agglomeration factory: Botania has no JEI
 * category for the Terrestrial Agglomeration Plate (it is not a recipe table), so this mod
 * ships a small category of its own ({@link TerrasteelRecipeCategory}).
 *
 * <p>Catalysts are queued through {@code IModRegistry} and resolved when JEI builds its
 * recipe registry, i.e. after every plugin has had its {@code register} call — so the order
 * in which Botania's plugin and ours load does not matter.
 */
@JEIPlugin
public class JEIPluginBotanicalMachinery implements IModPlugin {

    private static final String PURE_DAISY_UID = "botania.pureDaisy";
    private static final String MANA_POOL_UID = "botania.manaPool";
    private static final String RUNIC_ALTAR_UID = "botania.runicAltar";
    private static final String BREWERY_UID = "botania.brewery";
    private static final String PETALS_UID = "botania.petals";
    private static final String ELVEN_TRADE_UID = "botania.elvenTrade";

    @Override
    public void register(IModRegistry registry) {
        addCatalyst(registry, Registration.MECHANICAL_DAISY, PURE_DAISY_UID);
        addCatalyst(registry, Registration.MECHANICAL_MANA_POOL, MANA_POOL_UID);
        addCatalyst(registry, Registration.MECHANICAL_RUNIC_ALTAR, RUNIC_ALTAR_UID);
        addCatalyst(registry, Registration.MECHANICAL_BREWERY, BREWERY_UID);
        addCatalyst(registry, Registration.MECHANICAL_APOTHECARY, PETALS_UID);
        addCatalyst(registry, Registration.ALFHEIM_MARKET, ELVEN_TRADE_UID);

        // Clicking the arrow between input and output opens the recipe page.
        registry.addRecipeClickArea(GuiMechanicalManaPool.class,
                GuiMechanicalManaPool.ARROW_X, GuiMechanicalManaPool.ARROW_Y,
                GuiMechanicalManaPool.ARROW_W, GuiMechanicalManaPool.ARROW_H, MANA_POOL_UID);
        registry.addRecipeClickArea(GuiMechanicalRunicAltar.class,
                GuiMechanicalRunicAltar.ARROW_X, GuiMechanicalRunicAltar.ARROW_Y,
                GuiMechanicalRunicAltar.ARROW_W, GuiMechanicalRunicAltar.ARROW_H, RUNIC_ALTAR_UID);
        registry.addRecipeClickArea(GuiMechanicalBrewery.class,
                GuiMechanicalBrewery.ARROW_X, GuiMechanicalBrewery.ARROW_Y,
                GuiMechanicalBrewery.ARROW_W, GuiMechanicalBrewery.ARROW_H, BREWERY_UID);
        registry.addRecipeClickArea(GuiMechanicalApothecary.class,
                GuiMechanicalApothecary.ARROW_X, GuiMechanicalApothecary.ARROW_Y,
                GuiMechanicalApothecary.ARROW_W, GuiMechanicalApothecary.ARROW_H, PETALS_UID);
        registry.addRecipeClickArea(GuiAlfheimMarket.class,
                GuiAlfheimMarket.ARROW_X, GuiAlfheimMarket.ARROW_Y,
                GuiAlfheimMarket.ARROW_W, GuiAlfheimMarket.ARROW_H, ELVEN_TRADE_UID);
        registry.addRecipeClickArea(GuiIndustrialAgglomerationFactory.class,
                GuiIndustrialAgglomerationFactory.ARROW_X, GuiIndustrialAgglomerationFactory.ARROW_Y,
                GuiIndustrialAgglomerationFactory.ARROW_W, GuiIndustrialAgglomerationFactory.ARROW_H,
                TerrasteelRecipeCategory.UID);

        this.registerTerrasteelRecipe(registry);
    }

    private void registerTerrasteelRecipe(IModRegistry registry) {
        ItemStack manasteel = TileIndustrialAgglomerationFactory.manasteel();
        ItemStack pearl = TileIndustrialAgglomerationFactory.manaPearl();
        ItemStack diamond = TileIndustrialAgglomerationFactory.manaDiamond();
        ItemStack terrasteel = TileIndustrialAgglomerationFactory.terrasteel();
        if (manasteel.isEmpty() || pearl.isEmpty() || diamond.isEmpty() || terrasteel.isEmpty()) {
            return; // Botania's ore dictionary entries are missing: no page to show
        }

        registry.addRecipeCategories(new TerrasteelRecipeCategory(registry.getJeiHelpers().getGuiHelper()));
        registry.addRecipeHandlers(new IRecipeHandler<TerrasteelRecipeWrapper>() {
            @Override
            public Class<TerrasteelRecipeWrapper> getRecipeClass() {
                return TerrasteelRecipeWrapper.class;
            }

            @Override
            public String getRecipeCategoryUid(TerrasteelRecipeWrapper recipe) {
                return TerrasteelRecipeCategory.UID;
            }

            @Override
            public IRecipeWrapper getRecipeWrapper(TerrasteelRecipeWrapper recipe) {
                return recipe;
            }

            @Override
            public boolean isRecipeValid(TerrasteelRecipeWrapper recipe) {
                return true;
            }
        });
        registry.addRecipes(Collections.singletonList(
                new TerrasteelRecipeWrapper(manasteel, pearl, diamond, terrasteel)),
                TerrasteelRecipeCategory.UID);
        addCatalyst(registry, Registration.INDUSTRIAL_AGGLOMERATION_FACTORY, TerrasteelRecipeCategory.UID);
    }

    private static void addCatalyst(IModRegistry registry, Block block, String categoryUid) {
        if (block == null) {
            return;
        }
        registry.addRecipeCatalyst(new ItemStack(block), categoryUid);
    }
}
