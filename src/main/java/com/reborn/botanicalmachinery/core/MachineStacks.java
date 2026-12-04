package com.reborn.botanicalmachinery.core;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;

/**
 * Slot-range helpers shared by every machine, so "is there room for this result" is
 * answered the same way everywhere.
 *
 * <p>Both methods honour the per-slot limit of the handler, which matters for the
 * machines whose output slots hold one item (or 16) rather than a full stack.
 */
public final class MachineStacks {

    private MachineStacks() {
    }

    /**
     * @return true when the whole stack fits into the given slot range, either in an empty
     *         slot or on top of an identical stack.
     */
    public static boolean canStore(@Nonnull ItemStackHandler handler, int from, int to,
                                   @Nonnull ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        for (int slot = from; slot < to; slot++) {
            ItemStack existing = handler.getStackInSlot(slot);
            if (existing.isEmpty()) {
                if (stack.getCount() <= handler.getSlotLimit(slot)) {
                    return true;
                }
                continue;
            }
            if (ItemHandlerHelper.canItemStacksStack(existing, stack)
                    && existing.getCount() + stack.getCount()
                    <= Math.min(handler.getSlotLimit(slot), existing.getMaxStackSize())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Writes the stack into the first slot of the range that can hold it. Only call this
     * after {@link #canStore} returned true.
     *
     * @return true when the stack was placed
     */
    public static boolean store(@Nonnull ItemStackHandler handler, int from, int to,
                                @Nonnull ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        for (int slot = from; slot < to; slot++) {
            ItemStack existing = handler.getStackInSlot(slot);
            if (existing.isEmpty()) {
                if (stack.getCount() > handler.getSlotLimit(slot)) {
                    continue;
                }
                handler.setStackInSlot(slot, stack.copy());
                return true;
            }
            int limit = Math.min(handler.getSlotLimit(slot), existing.getMaxStackSize());
            if (ItemHandlerHelper.canItemStacksStack(existing, stack)
                    && existing.getCount() + stack.getCount() <= limit) {
                ItemStack merged = existing.copy();
                merged.grow(stack.getCount());
                handler.setStackInSlot(slot, merged);
                return true;
            }
        }
        return false;
    }
}
