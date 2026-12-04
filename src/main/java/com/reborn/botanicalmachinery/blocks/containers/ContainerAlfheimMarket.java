package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileAlfheimMarket;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** Four inputs in a 2x2 grid on the left, the trade result on the right (176x166). */
public class ContainerAlfheimMarket extends ContainerMachine<TileAlfheimMarket> {

    public ContainerAlfheimMarket(InventoryPlayer playerInventory, TileAlfheimMarket tile) {
        super(playerInventory, tile, TileAlfheimMarket.SLOT_COUNT);
        ItemStackHandler inventory = tile.getInventory();

        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotItemHandler(inventory, i, 26 + (i % 2) * 18, 26 + (i / 2) * 18));
        }
        this.addSlotToContainer(new SlotOutput(inventory, TileAlfheimMarket.SLOT_OUTPUT, 125, 35));

        this.addPlayerInventory(playerInventory, 8, 84);
    }
}
