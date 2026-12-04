package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalBrewery;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Mechanical Brewery: container in the middle, six ingredients around it, output on the
 * right. Layout mirrors upstream (176x192).
 */
public class ContainerMechanicalBrewery extends ContainerMachine<TileMechanicalBrewery> {

    public ContainerMechanicalBrewery(InventoryPlayer playerInventory, TileMechanicalBrewery tile) {
        super(playerInventory, tile, TileMechanicalBrewery.SLOT_COUNT);
        ItemStackHandler inventory = tile.getInventory();

        this.addSlotToContainer(new SlotItemHandler(inventory, 0, 44, 48));
        this.addSlotToContainer(new SlotItemHandler(inventory, 1, 29, 18));
        this.addSlotToContainer(new SlotItemHandler(inventory, 2, 59, 18));
        this.addSlotToContainer(new SlotItemHandler(inventory, 3, 14, 48));
        this.addSlotToContainer(new SlotItemHandler(inventory, 4, 74, 48));
        this.addSlotToContainer(new SlotItemHandler(inventory, 5, 29, 78));
        this.addSlotToContainer(new SlotItemHandler(inventory, 6, 59, 78));
        this.addSlotToContainer(new SlotOutput(inventory, 7, 128, 49));

        this.addPlayerInventory(playerInventory, 8, 110);
    }
}
