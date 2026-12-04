package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileIndustrialAgglomerationFactory;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** Three ingredients below, the terrasteel above (176x195, as upstream). */
public class ContainerIndustrialAgglomerationFactory extends ContainerMachine<TileIndustrialAgglomerationFactory> {

    public ContainerIndustrialAgglomerationFactory(InventoryPlayer playerInventory,
                                                   TileIndustrialAgglomerationFactory tile) {
        super(playerInventory, tile, TileIndustrialAgglomerationFactory.SLOT_COUNT);
        ItemStackHandler inventory = tile.getInventory();

        this.addSlotToContainer(new SlotItemHandler(inventory, 0, 61, 83));
        this.addSlotToContainer(new SlotItemHandler(inventory, 1, 80, 83));
        this.addSlotToContainer(new SlotItemHandler(inventory, 2, 99, 83));
        this.addSlotToContainer(new SlotOutput(inventory, TileIndustrialAgglomerationFactory.SLOT_OUTPUT, 80, 25));

        this.addPlayerInventory(playerInventory, 8, 113);
    }
}
