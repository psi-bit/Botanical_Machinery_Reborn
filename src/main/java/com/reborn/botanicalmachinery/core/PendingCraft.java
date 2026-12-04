package com.reborn.botanicalmachinery.core;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nonnull;

/**
 * The product of a craft that has already been paid for.
 *
 * <p>Every machine in this mod settles a recipe the way a crafting table does: the whole
 * cost — every ingredient plus the entire mana price — is taken in one step, and the
 * resulting {@link ItemStack} is written into this buffer in that same step. Because the
 * buffer is part of the tile entity's saved data, the transaction is atomic:
 *
 * <ul>
 *   <li>nothing is taken unless the machine can pay <em>and</em> has room for the result;</li>
 *   <li>the finished stack survives a chunk unload, a server restart or a world save in
 *       the middle of the animation — it no longer depends on the recipe table, on the
 *       input slots or on any mana still in the buffer;</li>
 *   <li>if every output slot is full the stack simply waits here, so paid-for items are
 *       never destroyed.</li>
 * </ul>
 *
 * <p>{@code total == 0} means the craft is instantaneous (mana pool, Alfheim market): the
 * stack is deliverable on the very tick it is buffered. A positive total is the animation
 * length; the stack is still stored up front, only the delivery is delayed.
 */
public final class PendingCraft {

    private static final String TAG_OUTPUT = "PendingOutput";
    private static final String TAG_PROGRESS = "CraftProgress";
    private static final String TAG_TOTAL = "CraftTotal";
    private static final String TAG_BLOCKED = "CraftBlocked";

    private ItemStack output = ItemStack.EMPTY;
    private int progress;
    private int total;

    /**
     * Client-side mirror of "finished, but waiting for a free output slot". The stack
     * itself never leaves the server, so the GUI cannot derive this on its own.
     */
    private boolean blocked;

    public boolean isEmpty() {
        return this.output.isEmpty();
    }

    /** True once the animation is over and the stack may be moved to an output slot. */
    public boolean isReady() {
        return !this.output.isEmpty() && this.progress >= this.total;
    }

    @Nonnull
    public ItemStack getOutput() {
        return this.output;
    }

    public int getProgress() {
        return this.progress;
    }

    public int getTotal() {
        return this.total;
    }

    /**
     * Records a paid-for result. Call this only after the ingredients and the mana have
     * been taken, so the buffer can never hold something the machine did not pay for.
     */
    public void begin(@Nonnull ItemStack result, int ticks) {
        this.output = result.copy();
        this.total = Math.max(0, ticks);
        // A sliver of progress on the first tick makes the GUI bar move immediately.
        this.progress = this.total == 0 ? 0 : 1;
    }

    /**
     * Advances the animation by one tick.
     *
     * @return true when the stack is ready to be delivered
     */
    public boolean advance() {
        if (this.output.isEmpty()) {
            this.clear();
            return false;
        }
        if (this.progress < this.total) {
            this.progress++;
        }
        return this.isReady();
    }

    public void clear() {
        this.output = ItemStack.EMPTY;
        this.progress = 0;
        this.total = 0;
        this.blocked = false;
    }

    /**
     * True when the product is sitting in the buffer because no output slot could take it.
     * Works on both sides: the server knows from the stack, the client from the last sync.
     */
    public boolean isBlocked() {
        return this.isReady() || this.blocked;
    }

    // --- persistence --------------------------------------------------------

    public void writeToNBT(@Nonnull NBTTagCompound compound) {
        if (this.output.isEmpty()) {
            return;
        }
        compound.setTag(TAG_OUTPUT, this.output.writeToNBT(new NBTTagCompound()));
        compound.setInteger(TAG_PROGRESS, this.progress);
        compound.setInteger(TAG_TOTAL, this.total);
    }

    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        this.output = compound.hasKey(TAG_OUTPUT, 10)
                ? new ItemStack(compound.getCompoundTag(TAG_OUTPUT))
                : ItemStack.EMPTY;
        this.progress = compound.getInteger(TAG_PROGRESS);
        this.total = compound.getInteger(TAG_TOTAL);
        if (this.output.isEmpty()) {
            this.clear();
        } else if (this.total <= 0) {
            // Instant machine saved between settlement and delivery: deliver on first tick.
            this.progress = 0;
        }
    }

    // --- network ------------------------------------------------------------

    /** Only the timing travels to the client; the stack itself stays on the server. */
    public void writeSync(@Nonnull NBTTagCompound compound) {
        compound.setInteger(TAG_PROGRESS, this.progress);
        compound.setInteger(TAG_TOTAL, this.total);
        compound.setBoolean(TAG_BLOCKED, this.isReady());
    }

    public void readSync(@Nonnull NBTTagCompound compound) {
        this.progress = compound.getInteger(TAG_PROGRESS);
        this.total = compound.getInteger(TAG_TOTAL);
        this.blocked = compound.getBoolean(TAG_BLOCKED);
    }
}
