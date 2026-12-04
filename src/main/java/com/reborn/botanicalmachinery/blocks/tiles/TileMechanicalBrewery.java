package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import com.reborn.botanicalmachinery.core.RecipeInput;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.brew.IBrewContainer;
import vazkii.botania.api.brew.IBrewItem;
import vazkii.botania.api.recipe.RecipeBrew;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Mechanical Brewery.
 *
 * <p>Slot 0 holds the container to fill (vial / flask / incense stick / blood pendant),
 * slots 1..6 hold the brew ingredients and slot 7 is the output. Mana, container and
 * ingredients are paid once, in the tick the brew starts; the finished brew is written to
 * {@link PendingCraft} at that same moment and only its delivery waits for the container's
 * own duration. A full output slot, or too little mana, means the machine does not start
 * and takes nothing.
 *
 * <p>Recipes are read live from {@code BotaniaAPI.brewRecipes}, so anything an addon
 * registers for the real Botanical Brewery works here too.
 */
public class TileMechanicalBrewery extends TileManaMachine {

    public static final int CAPACITY = 100_000;

    public static final int SLOT_CONTAINER = 0;
    public static final int INPUT_START = 1;
    public static final int INPUT_END = 7;      // exclusive
    public static final int SLOT_OUTPUT = 7;
    public static final int SLOT_COUNT = 8;

    private static final String TAG_INVENTORY = "Inventory";

    /** Ticks and mana per container type, from the design document. */
    private static final int VIAL_TICKS = 7 * 20;
    private static final int VIAL_MANA = 7_000;
    private static final int FLASK_TICKS = 12 * 20;
    private static final int FLASK_MANA = 12_000;
    private static final int INCENSE_TICKS = 40 * 20;
    private static final int INCENSE_MANA = 40_000;
    private static final int PENDANT_TICKS = 40 * 20;
    private static final int PENDANT_MANA = 40_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_OUTPUT ? 64 : 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot == SLOT_CONTAINER) {
                return isBrewContainer(stack);
            }
            if (slot >= INPUT_START && slot < INPUT_END) {
                return isBrewIngredient(stack);
            }
            // The machine writes its own product here; automation is blocked by the sides.
            return slot == SLOT_OUTPUT;
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot != SLOT_OUTPUT && !this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileMechanicalBrewery.this.markDirty();
        }
    };

    private final IItemHandler topAccess = new InsertOnly(this.inventory);
    private final IItemHandler bottomAccess = new OutputOnly(this.inventory);

    /** The already-paid-for brew, waiting for the animation to end. */
    private final PendingCraft pending = new PendingCraft();

    public TileMechanicalBrewery() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public int getProgress() {
        return this.pending.getProgress();
    }

    public int getMaxProgress() {
        return this.pending.getTotal();
    }

    /** True when the brew is finished but the output slot is occupied. */
    public boolean isOutputBlocked() {
        return this.pending.isBlocked();
    }

    public boolean isWorking() {
        return !this.pending.isEmpty();
    }

    public static boolean isBrewContainer(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IBrewContainer)) {
            return false;
        }
        // A container that already carries a brew cannot be filled again.
        return !(stack.getItem() instanceof IBrewItem) || stack.getTagCompound() == null
                || !stack.getTagCompound().hasKey("brewKey");
    }

    private static boolean isBrewIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeBrew recipe : BotaniaAPI.brewRecipes) {
            for (Object input : recipe.getInputs()) {
                if (RecipeInput.matches(input, stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    // --- recipe -------------------------------------------------------------

    /** The recipe whose ingredients are all present, with the slot feeding each input. */
    @Nullable
    private Found findRecipe() {
        ItemStack container = this.inventory.getStackInSlot(SLOT_CONTAINER);
        if (!isBrewContainer(container)) {
            return null;
        }
        for (RecipeBrew recipe : BotaniaAPI.brewRecipes) {
            int[] slots = RecipeInput.assignSlots(recipe.getInputs(), this.inventory, INPUT_START, INPUT_END);
            if (slots == null) {
                continue;
            }
            ItemStack output = recipe.getOutput(container.copy());
            if (output.isEmpty()) {
                continue;
            }
            return new Found(recipe, slots, output);
        }
        return null;
    }

    /** Container type decides both the duration and the mana cost. */
    private enum Kind {
        VIAL(VIAL_TICKS, VIAL_MANA),
        FLASK(FLASK_TICKS, FLASK_MANA),
        INCENSE(INCENSE_TICKS, INCENSE_MANA),
        PENDANT(PENDANT_TICKS, PENDANT_MANA);

        final int ticks;
        final int mana;

        Kind(int ticks, int mana) {
            this.ticks = ticks;
            this.mana = mana;
        }
    }

    /**
     * Classified by registry name rather than by item instance: Botania's vial and flask
     * share {@code ItemVial}, and hardcoding a field would break the moment an addon
     * registers its own container.
     */
    private static Kind kindOf(ItemStack container) {
        ResourceLocation id = container.getItem().getRegistryName();
        String path = id == null ? "" : id.getPath().toLowerCase(java.util.Locale.ROOT);
        if (path.contains("flask")) {
            return Kind.FLASK;
        }
        if (path.contains("incense")) {
            return Kind.INCENSE;
        }
        if (path.contains("pendant")) {
            return Kind.PENDANT;
        }
        return Kind.VIAL;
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
        this.startBrew();
    }

    /**
     * Settles one brew in a single step: check the recipe, check that the finished brew
     * fits, check the mana, then take the container, the ingredients and the mana — and
     * record the product. Failing any check leaves the machine untouched.
     */
    private void startBrew() {
        Found found = this.findRecipe();
        if (found == null) {
            return;
        }
        ItemStack container = this.inventory.getStackInSlot(SLOT_CONTAINER);
        // Read the container type before it is consumed: kindOf() needs a non-empty stack.
        Kind kind = kindOf(container);
        if (!MachineStacks.canStore(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, found.output)) {
            return;
        }
        if (!this.useMana(kind.mana)) {
            return;
        }
        // Paid in full: take the container and one of each ingredient right away.
        container.shrink(1);
        if (container.isEmpty()) {
            this.inventory.setStackInSlot(SLOT_CONTAINER, ItemStack.EMPTY);
        }
        for (int slot : found.slots) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
                }
            }
        }
        this.pending.begin(found.output, kind.ticks);
        this.sync();
    }

    /**
     * Moves the brew to the output slot when the animation is done. Without room it stays
     * buffered (and saved), instead of being dropped or destroyed.
     */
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
            return facing == EnumFacing.UP || facing == EnumFacing.DOWN
                    || (facing != null && facing.getAxis().isHorizontal());
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            if (facing == EnumFacing.DOWN) {
                return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.bottomAccess);
            }
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.topAccess);
        }
        return super.getCapability(capability, facing);
    }

    // --- drops --------------------------------------------------------------

    /** Breaking the brewery destroys everything inside, per the design document. */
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

    // --- helpers ------------------------------------------------------------

    private static final class Found {

        final RecipeBrew recipe;
        final int[] slots;
        final ItemStack output;

        Found(RecipeBrew recipe, int[] slots, ItemStack output) {
            this.recipe = recipe;
            this.slots = slots;
            this.output = output;
        }
    }

    /** Top and sides: insert only (container + ingredients). */
    private static class InsertOnly extends ItemStackHandler {

        protected final ItemStackHandler delegate;

        InsertOnly(ItemStackHandler delegate) {
            super(delegate.getSlots());
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return this.delegate.getSlots();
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

    /** Bottom: the finished brew only. */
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

    /** Kept for readability of the recipe search: the ingredient list of a brew. */
    static List<Object> inputsOf(RecipeBrew recipe) {
        return new ArrayList<>(recipe.getInputs());
    }
}
