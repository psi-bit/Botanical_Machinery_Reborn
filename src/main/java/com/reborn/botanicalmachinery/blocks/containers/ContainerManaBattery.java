package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileManaBattery;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Mana Battery: slot 0 charges an item from the battery, slot 1 drains an item into it
 * (176x166, same as upstream).
 */
public class ContainerManaBattery extends ContainerMachine<TileManaBattery> {

    public ContainerManaBattery(InventoryPlayer playerInventory, TileManaBattery tile) {
        super(playerInventory, tile, TileManaBattery.SLOT_COUNT);
        ItemStackHandler inventory = tile.getInventory();

        this.addSlotToContainer(new SlotItemHandler(inventory, TileManaBattery.SLOT_CHARGE, 53, 25));
        this.addSlotToContainer(new SlotItemHandler(inventory, TileManaBattery.SLOT_DRAIN, 107, 25));

        this.addPlayerInventory(playerInventory, 8, 84);
    }
}
