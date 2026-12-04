package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.blocks.BlockAlfheimMarket;
import com.reborn.botanicalmachinery.blocks.BlockIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.blocks.BlockManaBattery;
import com.reborn.botanicalmachinery.blocks.BlockManaEmeraldBlock;
import com.reborn.botanicalmachinery.blocks.BlockMechanicalApothecary;
import com.reborn.botanicalmachinery.blocks.BlockMechanicalBrewery;
import com.reborn.botanicalmachinery.blocks.BlockMechanicalDaisy;
import com.reborn.botanicalmachinery.blocks.BlockMechanicalManaPool;
import com.reborn.botanicalmachinery.blocks.BlockMechanicalRunicAltar;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalDaisy;
import com.reborn.botanicalmachinery.items.ItemManaEmerald;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manual registration, replacing upstream's {@code DeferredRegister} (a 1.13+ API
 * that has no 1.12.2 equivalent; here {@code GameRegistry}/forge registries are
 * filled directly during preInit).
 *
 * <p>The registration order mirrors upstream's so that ids and the creative tab
 * order stay comparable.
 */
@SuppressWarnings("ConstantConditions")
public final class Registration {

    /** Block -> its ItemBlock, iterated by the client proxy to register item models. */
    public static final Map<Block, Item> BLOCK_ITEMS = new LinkedHashMap<>();

    public static Block MANA_EMERALD_BLOCK;

    public static Block ALFHEIM_MARKET;
    public static Block INDUSTRIAL_AGGLOMERATION_FACTORY;
    public static Block MANA_BATTERY;
    public static Block MANA_BATTERY_CREATIVE;
    public static Block MECHANICAL_APOTHECARY;
    public static Block MECHANICAL_BREWERY;
    public static Block MECHANICAL_DAISY;
    public static Block MECHANICAL_MANA_POOL;
    public static Block MECHANICAL_RUNIC_ALTAR;

    public static Item MANA_EMERALD;

    private Registration() {
    }

    public static void init() {
        // Blocks, in upstream order.
        MANA_EMERALD_BLOCK = registerBlock(LibNames.MANA_EMERALD_BLOCK, new BlockManaEmeraldBlock());
        ALFHEIM_MARKET = registerBlock(LibNames.ALFHEIM_MARKET, new BlockAlfheimMarket());
        INDUSTRIAL_AGGLOMERATION_FACTORY = registerBlock(LibNames.INDUSTRIAL_AGGLOMERATION_FACTORY, new BlockIndustrialAgglomerationFactory());
        MANA_BATTERY = registerBlock(LibNames.MANA_BATTERY, new BlockManaBattery(BlockManaBattery.Variant.NORMAL));
        MANA_BATTERY_CREATIVE = registerBlock(LibNames.MANA_BATTERY_CREATIVE, new BlockManaBattery(BlockManaBattery.Variant.CREATIVE));
        MECHANICAL_APOTHECARY = registerBlock(LibNames.MECHANICAL_APOTHECARY, new BlockMechanicalApothecary());
        MECHANICAL_BREWERY = registerBlock(LibNames.MECHANICAL_BREWERY, new BlockMechanicalBrewery());
        MECHANICAL_DAISY = registerBlock(LibNames.MECHANICAL_DAISY, new BlockMechanicalDaisy());
        MECHANICAL_MANA_POOL = registerBlock(LibNames.MECHANICAL_MANA_POOL, new BlockMechanicalManaPool());
        MECHANICAL_RUNIC_ALTAR = registerBlock(LibNames.MECHANICAL_RUNIC_ALTAR, new BlockMechanicalRunicAltar());

        // Plain items.
        MANA_EMERALD = registerItem(LibNames.MANA_EMERALD, new ItemManaEmerald());

        // Tile entities.
        GameRegistry.registerTileEntity(TileMechanicalDaisy.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_DAISY));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalManaPool.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_MANA_POOL));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalRunicAltar.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_RUNIC_ALTAR));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalBrewery.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_BREWERY));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalApothecary.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MECHANICAL_APOTHECARY));
        GameRegistry.registerTileEntity(
                com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.INDUSTRIAL_AGGLOMERATION_FACTORY));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileAlfheimMarket.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.ALFHEIM_MARKET));
        GameRegistry.registerTileEntity(com.reborn.botanicalmachinery.blocks.tiles.TileManaBattery.class,
                new ResourceLocation(BotanicalMachineryReborn.MODID, LibNames.MANA_BATTERY));

        BotanicalMachineryReborn.logger.info("Registered {} blocks and {} items.",
                BLOCK_ITEMS.size(), BLOCK_ITEMS.size() + 1);
    }

    private static Block registerBlock(String name, Block block) {
        block.setRegistryName(BotanicalMachineryReborn.MODID, name);
        block.setTranslationKey(BotanicalMachineryReborn.MODID + "." + name);
        ForgeRegistries.BLOCKS.register(block);

        // Every block gets an ItemBlock, exactly like upstream's BlockItem entries.
        // The ItemBlock inherits the block's unlocalized name ("tile.<mod>.<name>")
        // and creative tab, so nothing has to be set here.
        ItemBlock itemBlock = new ItemBlock(block);
        itemBlock.setRegistryName(block.getRegistryName());
        ForgeRegistries.ITEMS.register(itemBlock);
        BLOCK_ITEMS.put(block, itemBlock);

        return block;
    }

    private static Item registerItem(String name, Item item) {
        item.setRegistryName(BotanicalMachineryReborn.MODID, name);
        item.setTranslationKey(BotanicalMachineryReborn.MODID + "." + name);
        item.setCreativeTab(BotanicalMachineryReborn.CREATIVE_TAB);
        ForgeRegistries.ITEMS.register(item);
        return item;
    }
}
