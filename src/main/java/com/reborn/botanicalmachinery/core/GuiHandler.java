package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.blocks.containers.ContainerAlfheimMarket;
import com.reborn.botanicalmachinery.blocks.containers.ContainerIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.blocks.containers.ContainerManaBattery;
import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalApothecary;
import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalBrewery;
import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalDaisy;
import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalManaPool;
import com.reborn.botanicalmachinery.blocks.containers.ContainerMechanicalRunicAltar;
import com.reborn.botanicalmachinery.blocks.tiles.TileAlfheimMarket;
import com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory;
import com.reborn.botanicalmachinery.blocks.tiles.TileManaBattery;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalApothecary;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalBrewery;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalDaisy;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalManaPool;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalRunicAltar;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

/**
 * 1.12.2 replacement for upstream's {@code ContainerType} + {@code NetworkHooks.openGui}.
 *
 * <p>{@link #getClientGuiElement} references client-only GUI classes; that is fine
 * because the method is never invoked on a dedicated server and the JVM only resolves
 * the reference when the branch actually runs.
 */
public class GuiHandler implements IGuiHandler {

    public static final int MECHANICAL_DAISY = 0;
    public static final int MECHANICAL_MANA_POOL = 1;
    public static final int MECHANICAL_RUNIC_ALTAR = 2;
    public static final int MECHANICAL_BREWERY = 3;
    public static final int MECHANICAL_APOTHECARY = 4;
    public static final int INDUSTRIAL_AGGLOMERATION_FACTORY = 5;
    public static final int ALFHEIM_MARKET = 6;
    public static final int MANA_BATTERY = 7;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        switch (id) {
            case MECHANICAL_DAISY:
                return tile instanceof TileMechanicalDaisy
                        ? new ContainerMechanicalDaisy(player.inventory, (TileMechanicalDaisy) tile) : null;
            case MECHANICAL_MANA_POOL:
                return tile instanceof TileMechanicalManaPool
                        ? new ContainerMechanicalManaPool(player.inventory, (TileMechanicalManaPool) tile) : null;
            case MECHANICAL_RUNIC_ALTAR:
                return tile instanceof TileMechanicalRunicAltar
                        ? new ContainerMechanicalRunicAltar(player.inventory, (TileMechanicalRunicAltar) tile) : null;
            case MECHANICAL_BREWERY:
                return tile instanceof TileMechanicalBrewery
                        ? new ContainerMechanicalBrewery(player.inventory, (TileMechanicalBrewery) tile) : null;
            case MECHANICAL_APOTHECARY:
                return tile instanceof TileMechanicalApothecary
                        ? new ContainerMechanicalApothecary(player.inventory, (TileMechanicalApothecary) tile) : null;
            case INDUSTRIAL_AGGLOMERATION_FACTORY:
                return tile instanceof TileIndustrialAgglomerationFactory
                        ? new ContainerIndustrialAgglomerationFactory(player.inventory,
                        (TileIndustrialAgglomerationFactory) tile) : null;
            case ALFHEIM_MARKET:
                return tile instanceof TileAlfheimMarket
                        ? new ContainerAlfheimMarket(player.inventory, (TileAlfheimMarket) tile) : null;
            case MANA_BATTERY:
                return tile instanceof TileManaBattery
                        ? new ContainerManaBattery(player.inventory, (TileManaBattery) tile) : null;
            default:
                return null;
        }
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        switch (id) {
            case MECHANICAL_DAISY:
                return tile instanceof TileMechanicalDaisy
                        ? new com.reborn.botanicalmachinery.client.GuiMechanicalDaisy(
                        new ContainerMechanicalDaisy(player.inventory, (TileMechanicalDaisy) tile),
                        player.inventory) : null;
            case MECHANICAL_MANA_POOL:
                return tile instanceof TileMechanicalManaPool
                        ? new com.reborn.botanicalmachinery.client.GuiMechanicalManaPool(
                        new ContainerMechanicalManaPool(player.inventory, (TileMechanicalManaPool) tile),
                        player.inventory) : null;
            case MECHANICAL_RUNIC_ALTAR:
                return tile instanceof TileMechanicalRunicAltar
                        ? new com.reborn.botanicalmachinery.client.GuiMechanicalRunicAltar(
                        new ContainerMechanicalRunicAltar(player.inventory, (TileMechanicalRunicAltar) tile),
                        player.inventory) : null;
            case MECHANICAL_BREWERY:
                return tile instanceof TileMechanicalBrewery
                        ? new com.reborn.botanicalmachinery.client.GuiMechanicalBrewery(
                        new ContainerMechanicalBrewery(player.inventory, (TileMechanicalBrewery) tile),
                        player.inventory) : null;
            case MECHANICAL_APOTHECARY:
                return tile instanceof TileMechanicalApothecary
                        ? new com.reborn.botanicalmachinery.client.GuiMechanicalApothecary(
                        new ContainerMechanicalApothecary(player.inventory, (TileMechanicalApothecary) tile),
                        player.inventory) : null;
            case INDUSTRIAL_AGGLOMERATION_FACTORY:
                return tile instanceof TileIndustrialAgglomerationFactory
                        ? new com.reborn.botanicalmachinery.client.GuiIndustrialAgglomerationFactory(
                        new ContainerIndustrialAgglomerationFactory(player.inventory,
                                (TileIndustrialAgglomerationFactory) tile),
                        player.inventory) : null;
            case ALFHEIM_MARKET:
                return tile instanceof TileAlfheimMarket
                        ? new com.reborn.botanicalmachinery.client.GuiAlfheimMarket(
                        new ContainerAlfheimMarket(player.inventory, (TileAlfheimMarket) tile),
                        player.inventory) : null;
            case MANA_BATTERY:
                return tile instanceof TileManaBattery
                        ? new com.reborn.botanicalmachinery.client.GuiManaBattery(
                        new ContainerManaBattery(player.inventory, (TileManaBattery) tile),
                        player.inventory) : null;
            default:
                return null;
        }
    }
}
