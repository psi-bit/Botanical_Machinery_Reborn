package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import com.reborn.botanicalmachinery.core.RecipeInput;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Industrial Agglomeration Factory — a single-block Terrestrial Agglomeration Plate.
 *
 * <p>Three input slots (one Manasteel Ingot, one Mana Pearl, one Mana Diamond in any
 * order) and one output slot. Each craft takes 500,000 mana and 5 seconds: five times the
 * throughput of the real plate, which needs 25 seconds for the same recipe.
 *
 * <p>Mana is paid up front together with the three ingots, so the mana bar drops the
 * moment a craft starts. The terrasteel is recorded in {@link PendingCraft} — and thus in
 * NBT — in that same tick; the five seconds only delay its delivery. Not enough mana or a
 * full output slot means the craft never starts and nothing is taken.
 */
public class TileIndustrialAgglomerationFactory extends TileManaMachine {

    /** The real plate caps at 500,000 mana, which is also exactly one craft. */
    public static final int CAPACITY = 500_000;
    public static final int MANA_PER_CRAFT = 500_000;

    public static final int INPUT_SLOTS = 3;
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_COUNT = 4;

    /** Five seconds: the design asks for 5x the speed of the real plate. */
    public static final int CRAFT_TICKS = 5 * 20;

    private static final String TAG_INVENTORY = "Inventory";

    private static ItemStack cachedManasteel = ItemStack.EMPTY;
    private static ItemStack cachedPearl = ItemStack.EMPTY;
    private static ItemStack cachedDiamond = ItemStack.EMPTY;
    private static ItemStack cachedTerrasteel = ItemStack.EMPTY;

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
            return isAgglomerationIngredient(stack);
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
            TileIndustrialAgglomerationFactory.this.markDirty();
        }
    };

    private final IItemHandler topAccess = new InsertOnly(this.inventory);
    private final IItemHandler bottomAccess = new OutputOnly(this.inventory);

    /** The already-paid-for terrasteel, waiting for the animation to end. */
    private final PendingCraft pending = new PendingCraft();

    public TileIndustrialAgglomerationFactory() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public int getProgress() {
        return this.pending.getProgress();
    }

    public int getMaxProgress() {
        return CRAFT_TICKS;
    }

    /** True when the terrasteel is finished but the output slot is occupied. */
    public boolean isOutputBlocked() {
        return this.pending.isBlocked();
    }

    // --- the three ingredients ----------------------------------------------

    public static ItemStack manasteel() {
        if (cachedManasteel.isEmpty()) {
            cachedManasteel = ore("ingotManasteel");
        }
        return cachedManasteel;
    }

    public static ItemStack manaPearl() {
        if (cachedPearl.isEmpty()) {
            cachedPearl = ore("manaPearl");
        }
        return cachedPearl;
    }

    public static ItemStack manaDiamond() {
        if (cachedDiamond.isEmpty()) {
            cachedDiamond = ore("manaDiamond");
        }
        return cachedDiamond;
    }

    public static ItemStack terrasteel() {
        if (cachedTerrasteel.isEmpty()) {
            cachedTerrasteel = ore("ingotTerrasteel");
        }
        return cachedTerrasteel;
    }

    private static ItemStack ore(String name) {
        NonNullList<ItemStack> ores = OreDictionary.getOres(name, false);
        if (ores.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = ores.get(0).copy();
        stack.setCount(1);
        return stack;
    }

    private static boolean isAgglomerationIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return matches(manasteel(), stack) || matches(manaPearl(), stack) || matches(manaDiamond(), stack);
    }

    private static boolean matches(ItemStack requirement, ItemStack stack) {
        return !requirement.isEmpty() && OreDictionary.itemMatches(requirement, stack, false);
    }

    @Nullable
    private int[] findIngredientSlots() {
        ItemStack[] requirements = {manasteel(), manaPearl(), manaDiamond()};
        for (ItemStack requirement : requirements) {
            if (requirement.isEmpty()) {
                return null; // Botania not fully loaded yet
            }
        }
        boolean[] used = new boolean[INPUT_SLOTS];
        int[] slots = new int[requirements.length];
        for (int i = 0; i < requirements.length; i++) {
            int found = -1;
            for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                if (!used[slot] && matches(requirements[i], this.inventory.getStackInSlot(slot))) {
                    found = slot;
                    break;
                }
            }
            if (found < 0) {
                return null;
            }
            used[found] = true;
            slots[i] = found;
        }
        return slots;
    }

    // --- ticking ------------------------------------------------------------

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }
        if (!this.pending.isEmpty()) {
            this.pending.advance();
            this.tryDeliver();
            if ((this.world.getTotalWorldTime() & 3L) == 0L) {
                this.sync();
            }
            return;
        }
        this.startCraft();
    }

    /**
     * One-shot settlement: the three ingots and the full 500,000 mana are taken together,
     * and the terrasteel is recorded as paid for. A missing ingredient combo, a full output
     * slot or a short mana buffer all end the attempt before anything is consumed.
     */
    private void startCraft() {
        int[] slots = this.findIngredientSlots();
        if (slots == null) {
            return;
        }
        ItemStack output = terrasteel();
        if (output.isEmpty()) {
            return;
        }
        if (!MachineStacks.canStore(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, output)) {
            return;
        }
        if (!this.useMana(MANA_PER_CRAFT)) {
            return;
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
        this.pending.begin(output, CRAFT_TICKS);
        this.sync();
    }

    /** Hands out the paid-for terrasteel once the five seconds are over. */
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

    /** Breaking the block loses the stored mana and every item inside. */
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

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        this.pending.writeSync(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        super.handleUpdateTag(tag);
        this.pending.readSync(tag);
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
