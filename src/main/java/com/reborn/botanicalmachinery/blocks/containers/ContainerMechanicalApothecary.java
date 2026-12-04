package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalApothecary;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Mechanical Apothecary: centre slot, 4x4 ingredient grid on the left and a 2x2 output
 * grid on the right (196x195, same as upstream).
 */
public class ContainerMechanicalApothecary extends ContainerMachine<TileMechanicalApothecary> {

    public ContainerMechanicalApothecary(InventoryPlayer playerInventory, TileMechanicalApothecary tile) {
        super(playerInventory, tile, TileMechanicalApothecary.SLOT_COUNT);
        ItemStackHandler inventory = tile.getInventory();

        this.addSlotToContainer(new SlotItemHandler(inventory, TileMechanicalApothecary.SLOT_EXTRA, 90, 43));

        for (int i = 0; i < 16; i++) {
            this.addSlotToContainer(new SlotItemHandler(inventory, TileMechanicalApothecary.INPUT_START + i,
                    8 + (i % 4) * 18, 26 + (i / 4) * 18));
        }
        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotOutput(inventory, TileMechanicalApothecary.OUTPUT_START + i,
                    118 + (i % 2) * 18, 54 + (i / 2) * 18));
        }

        this.addPlayerInventory(playerInventory, 18, 113);
    }
}
