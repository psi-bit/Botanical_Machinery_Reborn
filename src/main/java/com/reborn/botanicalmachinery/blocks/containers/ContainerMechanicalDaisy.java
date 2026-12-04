package com.reborn.botanicalmachinery.blocks.containers;

import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalDaisy;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

/**
 * Container for the mechanical daisy.
 *
 * <p>Slot layout is copied from upstream {@code ContainerMechanicalDaisy}: a ring
 * of eight slots (the centre is where the flower is drawn).
 *
 * <pre>
 *   0  1  2
 *   3     4
 *   5  6  7
 * </pre>
 *
 * <p>Hand-loading is allowed: a slot only accepts stacks the machine has a recipe for
 * ({@code TileMechanicalDaisy#isValidInput}, reached through the item handler), which is
 * also what rejects an empty bucket or a finished product when swapping.
 *
 * <p>The old shift-click helper lost items because it fed the player's own {@code ItemStack}
 * into {@code ItemStackHandler#insertItem} and then trusted the return value; see
 * {@link #fillMachineSlots} for the version that copies first.
 */
public class ContainerMechanicalDaisy extends Container {

    private static final int MACHINE_SLOTS = TileMechanicalDaisy.SLOTS;

    /** x/y grid positions of the eight slots, in upstream order. */
    private static final int[][] SLOT_GRID = {
            {0, 0}, {1, 0}, {2, 0},
            {0, 1}, {2, 1},
            {0, 2}, {1, 2}, {2, 2}
    };

    private final TileMechanicalDaisy tile;

    public ContainerMechanicalDaisy(InventoryPlayer playerInventory, TileMechanicalDaisy tile) {
        this.tile = tile;
        tile.openGui(playerInventory.player);

        ItemStackHandler inventory = tile.getInventory();
        for (int i = 0; i < MACHINE_SLOTS; i++) {
            this.addSlotToContainer(new SlotItemHandler(inventory, i,
                    79 + SLOT_GRID[i][0] * 21, 16 + SLOT_GRID[i][1] * 21));
        }

        // Player inventory, same anchor as upstream: 8 / 84.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public TileMechanicalDaisy getTile() {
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
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.inventorySlots.get(index);

        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            result = stack.copy();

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
        }

        return result;
    }

    /**
     * Shift-click from the player inventory into the machine: walk all eight slots and
     * drop one item into each.
     *
     * <p>Why not {@code Container#mergeItemStack}: it stops after the first slot that
     * accepted anything, so with a slot limit of 1 a 64-stack would only ever move one
     * block.
     *
     * <p>Why the copy: {@code ItemStackHandler#insertItem} can keep a reference to the
     * stack it is given (it does {@code stacks.set(slot, stack)} when the whole stack
     * fits) and returns the part that did *not* fit. Handing it {@code slot.getStack()}
     * therefore aliases the player's stack with the machine's, and shrinking one empties
     * both — the old version of this method did exactly that and silently destroyed
     * everything but the last item of a shift-clicked stack. Inserting a one-item copy and
     * only shrinking the original after the copy was accepted keeps the two independent.
     */
    private boolean fillMachineSlots(ItemStack stack) {
        ItemStackHandler inventory = this.tile.getInventory();
        boolean moved = false;

        for (int slot = 0; slot < MACHINE_SLOTS && !stack.isEmpty(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                continue;
            }
            if (!inventory.isItemValid(slot, stack)) {
                continue;
            }

            ItemStack single = stack.copy();
            single.setCount(1);

            ItemStack remainder = inventory.insertItem(slot, single, false);
            if (remainder.isEmpty()) {
                stack.shrink(1);
                moved = true;
            }
        }

        return moved;
    }
}
