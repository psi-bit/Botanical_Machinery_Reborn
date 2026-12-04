package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.blocks.BlockManaBattery;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import vazkii.botania.api.mana.IManaItem;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mana Battery — a mana pool with an item interface.
 *
 * <p>16,000,000 mana (a Botania pool holds 1,000,000, the Greater Ring 2,000,000). Slot 0
 * charges an item from the battery, slot 1 drains an item into the battery, both at
 * 5,000 mana per tick. The creative variant is a fixed 5,000,000 mana source/sink and
 * moves 5,000,000 per tick, so it fills a Terra Shatterer in ten seconds.
 *
 * <p>Because it implements {@code IManaPool} + {@code ISparkAttachable} through
 * {@link TileManaMachine}, sparks can sit on it and nearby mana spreaders can draw from it
 * exactly like from a real pool.
 */
public class TileManaBattery extends TileManaMachine {

    public static final int CAPACITY = 16_000_000;
    public static final int CREATIVE_CAPACITY = 5_000_000;

    public static final int SLOT_CHARGE = 0;
    public static final int SLOT_DRAIN = 1;
    public static final int SLOT_COUNT = 2;

    public static final int TRANSFER_RATE = 5_000;
    public static final int CREATIVE_TRANSFER_RATE = 5_000_000;

    private static final String TAG_INVENTORY = "Inventory";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof IManaItem;
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (!this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileManaBattery.this.markDirty();
        }
    };

    private boolean creative;
    private boolean creativeResolved;

    public TileManaBattery() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    /** True for the creative block; resolved from the block state on first use. */
    public boolean isCreative() {
        if (!this.creativeResolved && this.world != null) {
            Block block = this.world.getBlockState(this.pos).getBlock();
            this.creative = block instanceof BlockManaBattery
                    && ((BlockManaBattery) block).variant == BlockManaBattery.Variant.CREATIVE;
            this.creativeResolved = true;
        }
        return this.creative;
    }

    private int transferRate() {
        return this.isCreative() ? CREATIVE_TRANSFER_RATE : TRANSFER_RATE;
    }

    // --- mana ---------------------------------------------------------------

    @Override
    public int getManaCap() {
        return this.isCreative() ? CREATIVE_CAPACITY : CAPACITY;
    }

    @Override
    public int getCurrentMana() {
        // The creative battery always reports a full buffer.
        return this.isCreative() ? CREATIVE_CAPACITY : super.getCurrentMana();
    }

    @Override
    protected boolean useMana(int amount) {
        if (this.isCreative()) {
            return true; // infinite source, nothing to deduct
        }
        return super.useMana(amount);
    }

    @Override
    public void recieveMana(int amount) {
        if (this.isCreative()) {
            return; // fixed charge, never accepted
        }
        super.recieveMana(amount);
    }

    @Override
    public boolean isFull() {
        return this.isCreative() || super.isFull();
    }

    // --- ticking ------------------------------------------------------------

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }
        boolean changed = this.chargeItem();
        changed |= this.drainItem();
        if (changed) {
            this.sync();
        }
    }

    /** Slot 0: battery → item. */
    private boolean chargeItem() {
        ItemStack stack = this.inventory.getStackInSlot(SLOT_CHARGE);
        if (stack.isEmpty() || !(stack.getItem() instanceof IManaItem)) {
            return false;
        }
        IManaItem item = (IManaItem) stack.getItem();
        if (!item.canReceiveManaFromPool(stack, this)) {
            return false;
        }
        int space = item.getMaxMana(stack) - item.getMana(stack);
        if (space <= 0) {
            return false;
        }
        int amount = Math.min(this.transferRate(), Math.min(space, this.getCurrentMana()));
        if (amount <= 0) {
            return false;
        }
        item.addMana(stack, amount);
        if (!this.isCreative()) {
            this.mana = Math.max(0, this.mana - amount);
            this.markDirty();
        }
        return true;
    }

    /** Slot 1: item → battery. */
    private boolean drainItem() {
        ItemStack stack = this.inventory.getStackInSlot(SLOT_DRAIN);
        if (stack.isEmpty() || !(stack.getItem() instanceof IManaItem)) {
            return false;
        }
        IManaItem item = (IManaItem) stack.getItem();
        if (!item.canExportManaToPool(stack, this)) {
            return false;
        }
        int available = item.getMana(stack);
        if (available <= 0) {
            return false;
        }
        int space = this.getManaCap() - this.getCurrentMana();
        if (space <= 0) {
            return false;
        }
        int amount = Math.min(this.transferRate(), Math.min(available, space));
        if (amount <= 0) {
            return false;
        }
        item.addMana(stack, -amount);
        if (!this.isCreative()) {
            this.mana = Math.min(this.manaCap, this.mana + amount);
            this.markDirty();
        }
        return true;
    }

    // --- capabilities -------------------------------------------------------

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return facing != null && facing.getAxis().isHorizontal();
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return facing != null && facing.getAxis().isHorizontal()
                    ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory)
                    : null;
        }
        return super.getCapability(capability, facing);
    }

    // --- drops --------------------------------------------------------------

    public void clearContents() {
        this.inventory.setStackInSlot(SLOT_CHARGE, ItemStack.EMPTY);
        this.inventory.setStackInSlot(SLOT_DRAIN, ItemStack.EMPTY);
    }

    // --- nbt ----------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.inventory.deserializeNBT(compound.getCompoundTag(TAG_INVENTORY));
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag(TAG_INVENTORY, this.inventory.serializeNBT());
        return compound;
    }
}
