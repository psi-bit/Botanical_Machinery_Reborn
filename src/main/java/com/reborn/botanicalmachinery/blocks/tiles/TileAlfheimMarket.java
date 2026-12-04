package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import com.reborn.botanicalmachinery.core.RecipeInput;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.recipe.RecipeElvenTrade;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Alfheim Market — a one-block Alfheim Portal.
 *
 * <p>Four input slots, one output slot, 500 mana per trade. Recipes are read from
 * {@code BotaniaAPI.elvenTradeRecipes}, so the machine trades exactly what the real portal
 * trades. Mana has to arrive through an upgraded spark: a plain spark never pulls mana on
 * its own, which is precisely the "no upgrade, no power" rule from the design.
 *
 * <p>A trade is a single transaction: input and mana are taken together, the result is
 * recorded in {@link PendingCraft} (and in NBT) and handed to the output slot in the same
 * tick. Too little mana, or no room for the result, means the trade does not happen.
 */
public class TileAlfheimMarket extends TileManaMachine {

    public static final int CAPACITY = 100_000;
    public static final int MANA_PER_TRADE = 500;

    public static final int INPUT_SLOTS = 4;
    public static final int SLOT_OUTPUT = 4;
    public static final int SLOT_COUNT = 5;

    private static final String TAG_INVENTORY = "Inventory";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_OUTPUT ? 64 : 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot >= INPUT_SLOTS) {
                return false;
            }
            return isTradeIngredient(stack);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot < INPUT_SLOTS && !this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileAlfheimMarket.this.markDirty();
        }
    };

    private final IItemHandler topAccess = new InsertOnly(this.inventory);
    private final IItemHandler bottomAccess = new OutputOnly(this.inventory);

    /** The already-paid-for trade result; empty except for the tick it is produced in. */
    private final PendingCraft pending = new PendingCraft();

    public TileAlfheimMarket() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    private static boolean isTradeIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeElvenTrade recipe : BotaniaAPI.elvenTradeRecipes) {
            for (Object input : recipe.getInputs()) {
                if (RecipeInput.matches(input, stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    // --- trading ------------------------------------------------------------

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }
        // Normally delivered in the same tick it was created; this is the safety net for a
        // trade that was saved between settlement and delivery.
        if (!this.pending.isEmpty()) {
            this.pending.advance();
            this.tryDeliver();
            return;
        }
        this.tryTrade();
    }

    /**
     * One trade as a single transaction. The checks run before anything is consumed, so an
     * interrupted or impossible trade never costs the player an item or any mana.
     */
    private void tryTrade() {
        if (!this.hasInputs()) {
            return;
        }
        for (RecipeElvenTrade recipe : BotaniaAPI.elvenTradeRecipes) {
            int[] slots = RecipeInput.assignSlots(recipe.getInputs(), this.inventory, 0, INPUT_SLOTS);
            if (slots == null) {
                continue;
            }
            List<ItemStack> outputs = recipe.getOutputs();
            if (outputs.isEmpty()) {
                continue;
            }
            ItemStack output = outputs.get(0).copy();
            if (output.isEmpty()) {
                continue;
            }
            if (!MachineStacks.canStore(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, output)) {
                continue; // output full: try the next recipe, but take nothing yet
            }
            if (!this.useMana(MANA_PER_TRADE)) {
                return; // recipes are tried in order; no mana means no trade at all
            }
            for (int slot : slots) {
                ItemStack stack = this.inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    stack.shrink(1);
                    if (stack.isEmpty()) {
                        this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
                    }
                }
            }
            this.pending.begin(output, 0);
            this.markDirty();
            this.tryDeliver();
            return;
        }
    }

    private boolean tryDeliver() {
        if (!this.pending.isReady()) {
            return false;
        }
        if (!MachineStacks.canStore(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, this.pending.getOutput())) {
            return false;
        }
        MachineStacks.store(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, this.pending.getOutput());
        this.pending.clear();
        this.sync();
        return true;
    }

    private boolean hasInputs() {
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            if (!this.inventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // --- capabilities -------------------------------------------------------

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return facing == EnumFacing.UP || facing == EnumFacing.DOWN;
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            if (facing == EnumFacing.UP) {
                return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.topAccess);
            }
            if (facing == EnumFacing.DOWN) {
                return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.bottomAccess);
            }
            return null;
        }
        return super.getCapability(capability, facing);
    }

    // --- drops --------------------------------------------------------------

    public void clearContents() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        this.pending.clear();
    }

    // --- nbt ----------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.inventory.deserializeNBT(compound.getCompoundTag(TAG_INVENTORY));
        this.pending.readFromNBT(compound);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag(TAG_INVENTORY, this.inventory.serializeNBT());
        this.pending.writeToNBT(compound);
        return compound;
    }

    // --- handlers -----------------------------------------------------------

    private static class InsertOnly extends ItemStackHandler {

        private final ItemStackHandler delegate;

        InsertOnly(ItemStackHandler delegate) {
            super(INPUT_SLOTS);
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return INPUT_SLOTS;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.delegate.getStackInSlot(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.delegate.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return this.delegate.isItemValid(slot, stack);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return this.delegate.insertItem(slot, stack, simulate);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    }

    private static class OutputOnly extends ItemStackHandler {

        private final ItemStackHandler delegate;

        OutputOnly(ItemStackHandler delegate) {
            super(1);
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.delegate.getStackInSlot(SLOT_OUTPUT);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.delegate.getSlotLimit(SLOT_OUTPUT);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return stack;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return this.delegate.extractItem(SLOT_OUTPUT, amount, simulate);
        }
    }
}
