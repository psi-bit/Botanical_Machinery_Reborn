package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.IGuiUsers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

/**
 * Shared plumbing for the machine containers: the "block cannot be broken while someone
 * has the GUI open" bookkeeping, the distance check and a shift-click implementation that
 * never shares an {@link ItemStack} instance between the player and the machine.
 */
public abstract class ContainerMachine<T extends TileEntity> extends Container {

    protected final T tile;
    private final IGuiUsers users;
    protected final int machineSlots;

    protected ContainerMachine(InventoryPlayer playerInventory, T tile, int machineSlots) {
        this.tile = tile;
        this.machineSlots = machineSlots;
        this.users = tile instanceof IGuiUsers ? (IGuiUsers) tile : null;
        if (this.users != null) {
            this.users.openGui(playerInventory.player);
        }
    }

    public T getTile() {
        return this.tile;
    }

    protected void addPlayerInventory(InventoryPlayer playerInventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9,
                        left + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlotToContainer(new Slot(playerInventory, col, left + col * 18, top + 58));
        }
    }

    @Override
    public boolean canInteractWith(@Nonnull EntityPlayer player) {
        return this.tile.getWorld() != null
                && this.tile.getPos().distanceSq(player.posX, player.posY, player.posZ) <= 64.0D;
    }

    @Override
    public void onContainerClosed(@Nonnull EntityPlayer player) {
        super.onContainerClosed(player);
        if (this.users != null) {
            this.users.closeGui(player);
        }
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

        if (index < this.machineSlots) {
            if (!this.mergeItemStack(stack, this.machineSlots, this.inventorySlots.size(), true)) {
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
     * Puts one item at a time into the machine, handing the handler a copy so the player's
     * stack and the slot can never end up being the same object (the classic
     * {@code ItemStackHandler#insertItem} trap on 1.12.2).
     */
    private boolean fillMachineSlots(ItemStack stack) {
        boolean moved = false;
        for (int index = 0; index < this.machineSlots && !stack.isEmpty(); index++) {
            Slot slot = this.inventorySlots.get(index);
            if (!(slot instanceof SlotItemHandler) || !slot.isItemValid(stack) || slot.getHasStack()) {
                continue;
            }
            IItemHandler handler = ((SlotItemHandler) slot).getItemHandler();
            ItemStack single = stack.copy();
            single.setCount(1);
            if (handler.insertItem(slot.getSlotIndex(), single, false).isEmpty()) {
                stack.shrink(1);
                moved = true;
            }
        }
        return moved;
    }

    /** Output slot: readable, never placeable by hand. */
    protected static class SlotOutput extends SlotItemHandler {

        public SlotOutput(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }
    }
}
