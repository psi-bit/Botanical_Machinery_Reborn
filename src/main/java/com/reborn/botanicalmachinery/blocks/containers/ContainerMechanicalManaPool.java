package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalManaPool;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

/**
 * Container for the mechanical mana pool.
 *
 * <p>Slot indices match the tile entity's: 0 catalyst (lower left), 1 input (upper left),
 * 2 output (right). Layout mirrors upstream.
 */
public class ContainerMechanicalManaPool extends Container {

    private static final int MACHINE_SLOTS = 3;

    private final TileMechanicalManaPool tile;

    public ContainerMechanicalManaPool(InventoryPlayer playerInventory, TileMechanicalManaPool tile) {
        this.tile = tile;
        tile.openGui(playerInventory.player);

        ItemStackHandler inventory = tile.getInventory();
        this.addSlotToContainer(new SlotItemHandler(inventory, TileMechanicalManaPool.SLOT_CATALYST, 53, 47));
        this.addSlotToContainer(new SlotItemHandler(inventory, TileMechanicalManaPool.SLOT_INPUT, 53, 25));
        this.addSlotToContainer(new SlotOutput(inventory, TileMechanicalManaPool.SLOT_OUTPUT, 111, 37));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public TileMechanicalManaPool getTile() {
        return this.tile;
    }

    @Override
    public boolean canInteractWith(@Nonnull EntityPlayer player) {
        return this.tile.getWorld() != null
                && this.tile.getPos().distanceSq(player.posX, player.posY, player.posZ) <= 64.0D;
    }

    @Override
    public void onContainerClosed(@Nonnull EntityPlayer player) {
        super.onContainerClosed(player);
        this.tile.closeGui(player);
    }

    @Nonnull
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getStack();
        ItemStack result = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.mergeItemStack(stack, MACHINE_SLOTS, this.inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.fillMachineSlots(stack)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }

    /**
     * Moves one item at a time into the machine, always handing the handler a copy so the
     * player's stack and the slot can never end up being the same object.
     */
    private boolean fillMachineSlots(ItemStack stack) {
        ItemStackHandler inventory = this.tile.getInventory();
        boolean moved = false;

        // Input first, then the catalyst slot, mirroring the upstream slot order.
        int[] order = {TileMechanicalManaPool.SLOT_INPUT, TileMechanicalManaPool.SLOT_CATALYST};
        for (int slot : order) {
            if (stack.isEmpty()) {
                break;
            }
            if (!inventory.getStackInSlot(slot).isEmpty() || !inventory.isItemValid(slot, stack)) {
                continue;
            }
            ItemStack single = stack.copy();
            single.setCount(1);
            if (inventory.insertItem(slot, single, false).isEmpty()) {
                stack.shrink(1);
                moved = true;
            }
        }
        return moved;
    }

    /** Output slot: readable, never placeable by hand. */
    private static class SlotOutput extends SlotItemHandler {

        SlotOutput(ItemStackHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }
    }
}
