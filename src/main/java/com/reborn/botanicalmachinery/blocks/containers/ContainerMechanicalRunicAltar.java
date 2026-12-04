package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalRunicAltar;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

/**
 * Container for the mechanical runic altar.
 *
 * <p>Left 4x4 grid = the sixteen ingredient slots, right 4x4 grid = the sixteen output
 * slots, matching the upstream layout (216x195 GUI). Slot indices equal the tile entity
 * slot indices, so slot 0..15 are inputs and 16..31 are outputs.
 */
public class ContainerMechanicalRunicAltar extends Container {

    private static final int INPUT_SLOTS = TileMechanicalRunicAltar.INPUT_SLOTS;
    private static final int MACHINE_SLOTS = TileMechanicalRunicAltar.SLOT_COUNT;

    private final TileMechanicalRunicAltar tile;

    public ContainerMechanicalRunicAltar(InventoryPlayer playerInventory, TileMechanicalRunicAltar tile) {
        this.tile = tile;
        tile.openGui(playerInventory.player);

        ItemStackHandler inventory = tile.getInventory();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            this.addSlotToContainer(new SlotItemHandler(inventory, i,
                    8 + (i % 4) * 18, 26 + (i / 4) * 18));
        }
        for (int i = 0; i < INPUT_SLOTS; i++) {
            this.addSlotToContainer(new SlotOutput(inventory, INPUT_SLOTS + i,
                    118 + (i % 4) * 18, 26 + (i / 4) * 18));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 28 + col * 18, 113 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlotToContainer(new Slot(playerInventory, col, 28 + col * 18, 171));
        }
    }

    public TileMechanicalRunicAltar getTile() {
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
        } else if (!this.fillInputs(stack)) {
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
     * Shift-click from the player inventory: one item per input slot, always inserting a
     * copy so the player's stack is never aliased with the machine slot.
     */
    private boolean fillInputs(ItemStack stack) {
        ItemStackHandler inventory = this.tile.getInventory();
        boolean moved = false;

        for (int slot = 0; slot < INPUT_SLOTS && !stack.isEmpty(); slot++) {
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
