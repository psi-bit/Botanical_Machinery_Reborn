package com.reborn.botanicalmachinery.blocks.tiles;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.recipe.RecipePureDaisy;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Mechanical Daisy — eight independent pure-daisy conversions in one block.
 *
 * <p>Recipes are read live from {@code BotaniaAPI.pureDaisyRecipes}, so every recipe
 * the real pure daisy has (including ones added by other addons) works here too.
 *
 * <p><b>How 1.12.2 stores those recipes</b> (verified by decompiling
 * {@code ModPureDaisyRecipes}): six of the seven recipes use an <em>ore dictionary
 * name</em> as their input, not a block —
 * <pre>
 *   stone      -&gt; livingrock      logWood  -&gt; livingwood
 *   netherrack -&gt; cobblestone     soulSand -&gt; sand
 *   ice        -&gt; packed ice      blockBlaze -&gt; obsidian
 *   water (Block) -&gt; snow
 * </pre>
 * {@code RecipePureDaisy#matches} turns the candidate state into an ItemStack and asks
 * the ore dictionary, which silently fails whenever a pack registers the key later or
 * under a slightly different name. This class therefore does its own matching
 * ({@link #accepts}) with an extra registry-name fallback, so an oredict-named recipe
 * can never be missed just because the lookup came back empty.
 *
 * <p><b>Fluids.</b> The water recipe takes a fluid, which an item slot cannot hold, so
 * a filled bucket stands in for it: the bucket is accepted as input, the fluid's block
 * state is matched against the recipe, and the empty bucket is handed back. If the
 * recipe's result is itself a fluid, the bucket comes back filled with it instead.
 * The byproduct needs a free slot; when there is none the conversion simply waits, so
 * no item is ever lost.
 *
 * <p>Torcherino and similar accelerators work out of the box: they re-run
 * {@link #update()} several times per tick, and all progress lives here.
 */
public class TileMechanicalDaisy extends TileEntity implements ITickable, IGuiUsers {

    public static final int SLOTS = 8;

    private static final String TAG_INVENTORY = "Inventory";
    private static final String TAG_WORKING_TICKS = "WorkingTicks";

    private final DaisyInventory inventory = new DaisyInventory();
    private final int[] workingTicks = new int[SLOTS];

    /**
     * What the machine itself put into each slot, i.e. the only stacks the bottom side
     * may hand out. Without this an input that lands in a slot still flagged as
     * "finished" (a hopper can insert on the very tick after the output was pulled)
     * would be extracted again — that is, the machine would output its own inputs.
     */
    private final ItemStack[] produced = new ItemStack[SLOTS];

    private final java.util.Set<java.util.UUID> users = new java.util.HashSet<>();

    private final IItemHandler insertOnly = new InsertOnlyHandler(this.inventory);
    private final IItemHandler extractOnly = new ExtractOnlyHandler(this.inventory);

    private static boolean recipesLogged;

    public TileMechanicalDaisy() {
        java.util.Arrays.fill(this.produced, ItemStack.EMPTY);
    }

    /**
     * True only when the slot still holds exactly what the machine produced there.
     * Anything else (a new input pushed in by a hopper, or the output already taken)
     * means the slot is not an output anymore.
     */
    private boolean isFinishedOutput(int slot) {
        ItemStack current = this.inventory.getStackInSlot(slot);
        ItemStack expected = this.produced[slot];
        return this.workingTicks[slot] == -1
                && !current.isEmpty()
                && !expected.isEmpty()
                && ItemStack.areItemStacksEqual(current, expected);
    }

    @Override
    public void update() {
        if (this.world == null || this.world.isRemote) {
            return;
        }

        boolean dirty = false;

        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack input = this.inventory.getStackInSlot(slot);
            if (input.isEmpty()) {
                if (this.workingTicks[slot] != 0 || !this.produced[slot].isEmpty()) {
                    this.workingTicks[slot] = 0;
                    this.produced[slot] = ItemStack.EMPTY;
                    dirty = true;
                }
                continue;
            }

            // -1: output sitting in the slot, wait until something takes it out.
            // The flag alone is not enough: a hopper may have replaced the output with a
            // fresh input, in which case the slot must go back to normal processing.
            if (this.workingTicks[slot] < 0) {
                if (this.isFinishedOutput(slot)) {
                    continue;
                }
                this.workingTicks[slot] = 0;
                this.produced[slot] = ItemStack.EMPTY;
                dirty = true;
            }

            Conversion conversion = this.findConversion(input);
            if (conversion == null) {
                this.workingTicks[slot] = 0;
                continue;
            }

            int time = Math.max(1, conversion.recipe.getTime());
            if (this.workingTicks[slot] < time) {
                this.workingTicks[slot]++;
                continue;
            }

            ItemStack output = conversion.createOutput();
            if (output.isEmpty()) {
                this.workingTicks[slot] = 0;
                continue;
            }

            // A fluid input consumes the bucket; the empty bucket has to go somewhere.
            int containerSlot = -1;
            if (!conversion.containerItem.isEmpty()) {
                containerSlot = this.findEmptySlot(slot);
                if (containerSlot < 0) {
                    // No room for the byproduct yet: keep the conversion pending
                    // instead of eating the bucket.
                    continue;
                }
            }

            this.inventory.setStackInSlot(slot, output);
            this.produced[slot] = output.copy();
            this.workingTicks[slot] = -1;
            if (containerSlot >= 0) {
                ItemStack container = conversion.containerItem.copy();
                this.inventory.setStackInSlot(containerSlot, container);
                this.produced[containerSlot] = container.copy();
                // Mark it as a finished output too, otherwise the bottom-facing handler
                // would never let a hopper take the empty bucket out.
                this.workingTicks[containerSlot] = -1;
            }
            dirty = true;
        }

        if (dirty) {
            this.markDirty();
        }
    }

    private int findEmptySlot(int exclude) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slot != exclude && this.inventory.getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /** One-shot diagnostic: makes "recipe X is missing" visible in the log. */
    public static void logRecipeTable() {
        if (recipesLogged) {
            return;
        }
        recipesLogged = true;
        StringBuilder builder = new StringBuilder();
        for (RecipePureDaisy recipe : BotaniaAPI.pureDaisyRecipes) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(String.valueOf(recipe.getInput()))
                    .append(" -> ")
                    .append(recipe.getOutputState() == null ? "null"
                            : String.valueOf(recipe.getOutputState().getBlock().getRegistryName()));
        }
        com.reborn.botanicalmachinery.BotanicalMachineryReborn.logger
                .info("Pure daisy recipe table ({} entries): {}", BotaniaAPI.pureDaisyRecipes.size(), builder);
    }

    // --- matching -----------------------------------------------------------

    /** A recipe plus the container bookkeeping needed to run it. */
    private static final class Conversion {

        final RecipePureDaisy recipe;
        /** What the input container turns into (empty bucket); empty when not applicable. */
        final ItemStack containerItem;

        Conversion(RecipePureDaisy recipe, ItemStack containerItem) {
            this.recipe = recipe;
            this.containerItem = containerItem;
        }

        /**
         * Blocks become their item; fluid results become a filled bucket, which is how
         * "if the result is still a fluid, give the bucket of that fluid back" works.
         */
        ItemStack createOutput() {
            IBlockState state = this.recipe.getOutputState();
            if (state == null || state.getBlock() == null) {
                return ItemStack.EMPTY;
            }
            Fluid fluid = FluidRegistry.lookupFluidForBlock(state.getBlock());
            if (fluid != null) {
                return FluidUtil.getFilledBucket(new FluidStack(fluid, Fluid.BUCKET_VOLUME));
            }
            Block block = state.getBlock();
            return new ItemStack(block, 1, block.getMetaFromState(state));
        }

        boolean hasFluidOutput() {
            IBlockState state = this.recipe.getOutputState();
            return state != null && FluidRegistry.lookupFluidForBlock(state.getBlock()) != null;
        }
    }

    @Nullable
    private Conversion findConversion(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        IBlockState state = null;
        ItemStack containerItem = ItemStack.EMPTY;

        // A bucket stands in for the fluid: match the recipe against the fluid's block.
        FluidStack contained = FluidUtil.getFluidContained(stack);
        if (contained != null) {
            Block fluidBlock = contained.getFluid().getBlock();
            if (fluidBlock != null) {
                state = fluidBlock.getDefaultState();
                containerItem = emptyContainerOf(stack);
            }
        }

        if (state == null && stack.getItem() instanceof net.minecraft.item.ItemBlock) {
            Block block = ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock();
            state = block.getStateFromMeta(stack.getMetadata());
        }

        if (state == null) {
            return null;
        }

        for (RecipePureDaisy recipe : BotaniaAPI.pureDaisyRecipes) {
            if (accepts(recipe, stack, state)) {
                Conversion conversion = new Conversion(recipe, containerItem);
                // Result is a fluid: the bucket is reused, nothing to hand back.
                return conversion.hasFluidOutput() ? new Conversion(recipe, ItemStack.EMPTY) : conversion;
            }
        }
        return null;
    }

    /**
     * The container an item leaves behind, e.g. a water bucket leaves an empty bucket.
     * Returns {@link ItemStack#EMPTY} when the item is not a container, or when the
     * "container item" is the item itself (emptying it would duplicate).
     */
    private static ItemStack emptyContainerOf(ItemStack stack) {
        ItemStack container = stack.getItem().getContainerItem(stack);
        if (container.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (container.getItem() == stack.getItem() && container.getMetadata() == stack.getMetadata()
                && ItemStack.areItemStackTagsEqual(container, stack)) {
            return ItemStack.EMPTY;
        }
        container.setCount(1);
        return container;
    }

    /**
     * Own implementation of {@code RecipePureDaisy#matches}, because In 1.12.2 six of
     * the seven recipes are keyed by an ore dictionary name and the stock lookup fails
     * silently when that name is registered late or spelled differently by the pack.
     */
    private static boolean accepts(RecipePureDaisy recipe, ItemStack stack, IBlockState state) {
        Object input = recipe.getInput();

        if (input instanceof Block) {
            return state.getBlock() == input;
        }
        if (input instanceof IBlockState) {
            return state == input;
        }
        if (input instanceof ItemStack) {
            return OreDictionary.itemMatches((ItemStack) input, stack, false);
        }
        if (input instanceof String) {
            return matchesOreDict((String) input, stack, state);
        }
        return false;
    }

    private static boolean matchesOreDict(String key, ItemStack stack, IBlockState state) {
        for (ItemStack ore : OreDictionary.getOres(key, false)) {
            if (OreDictionary.itemMatches(ore, stack, false)) {
                return true;
            }
        }

        // Fallback: compare the recipe key with the block's registry name so a missing
        // or renamed ore dictionary entry cannot silently disable a vanilla conversion.
        //   netherrack / ice / soulSand / blockBlaze  vs  netherrack / ice / soul_sand / blazeblock
        ResourceLocation name = state.getBlock().getRegistryName();
        return name != null && normalize(key).equals(normalize(name.getPath()));
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace("_", "").replace("block", "");
    }

    public boolean isValidInput(ItemStack stack) {
        return this.findConversion(stack) != null;
    }

    public DaisyInventory getInventory() {
        return this.inventory;
    }

    /** True while at least one slot still has something to do (used by the GUI later). */
    public boolean isWorking() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!this.inventory.getStackInSlot(slot).isEmpty() && this.workingTicks[slot] >= 0) {
                return true;
            }
        }
        return false;
    }

    // --- capabilities -------------------------------------------------------

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return true;
        }
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            if (facing == null) {
                return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
            }
            // Upstream: input from above and the sides, output only at the bottom.
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(
                    facing == EnumFacing.DOWN ? this.extractOnly : this.insertOnly);
        }
        return super.getCapability(capability, facing);
    }

    // --- nbt ----------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.inventory.deserializeNBT(compound.getCompoundTag(TAG_INVENTORY));

        NBTTagList ticks = compound.getTagList(TAG_WORKING_TICKS, 3);
        for (int i = 0; i < SLOTS; i++) {
            this.workingTicks[i] = i < ticks.tagCount() ? ticks.getIntAt(i) : 0;
            // Rebuild "what the machine produced" from the saved slot contents: a slot
            // still flagged as finished must stay extractable after a reload.
            ItemStack stack = this.inventory.getStackInSlot(i);
            this.produced[i] = this.workingTicks[i] == -1 && !stack.isEmpty()
                    ? stack.copy()
                    : ItemStack.EMPTY;
        }
    }

    @Override
    @Nonnull
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag(TAG_INVENTORY, this.inventory.serializeNBT());

        NBTTagList ticks = new NBTTagList();
        for (int slot = 0; slot < SLOTS; slot++) {
            ticks.appendTag(new net.minecraft.nbt.NBTTagInt(this.workingTicks[slot]));
        }
        compound.setTag(TAG_WORKING_TICKS, ticks);
        return compound;
    }

    public void dropContents(EntityPlayer player) {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(this.world, this.pos.getX(), this.pos.getY(), this.pos.getZ(), stack);
            }
        }
    }

    /** Breaking the daisy destroys materials and finished products alike. */
    public void clearContents() {
        for (int slot = 0; slot < SLOTS; slot++) {
            this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
            this.workingTicks[slot] = 0;
            this.produced[slot] = ItemStack.EMPTY;
        }
    }

    // --- GUI users ----------------------------------------------------------

    @Override
    public boolean isInUse() {
        return !this.users.isEmpty();
    }

    @Override
    public void openGui(EntityPlayer player) {
        if (this.world != null && !this.world.isRemote) {
            this.users.add(player.getUniqueID());
        }
    }

    @Override
    public void closeGui(EntityPlayer player) {
        if (this.world != null && !this.world.isRemote) {
            this.users.remove(player.getUniqueID());
        }
    }

    // --- inventories --------------------------------------------------------

    public class DaisyInventory extends ItemStackHandler {

        DaisyInventory() {
            super(SLOTS);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return TileMechanicalDaisy.this.isValidInput(stack);
        }

        /**
         * Forge 1.12.2's {@code ItemStackHandler#insertItem} never calls
         * {@link #isItemValid} (that check only exists in 1.13+), so hoppers and pipes
         * could push cobblestone — which has no pure daisy recipe — into the machine where
         * it would sit forever. Reject it here so every insertion path is filtered.
         */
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
            TileMechanicalDaisy.this.markDirty();
        }

        /**
         * Taking the product out by hand has to clear the "finished" state as well,
         * otherwise a hopper that inserts the very same item right afterwards would be
         * mistaken for the old output.
         */
        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack extracted = super.extractItem(slot, amount, simulate);
            if (!simulate && !extracted.isEmpty() && this.getStackInSlot(slot).isEmpty()) {
                TileMechanicalDaisy.this.workingTicks[slot] = 0;
                TileMechanicalDaisy.this.produced[slot] = ItemStack.EMPTY;
            }
            return extracted;
        }
    }

    /** Delegates to the real inventory so both wrappers stay in sync. */
    private abstract static class DelegatingHandler extends ItemStackHandler {

        protected final ItemStackHandler delegate;

        DelegatingHandler(ItemStackHandler delegate) {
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
    }

    /** Sides and top: can only put items in. */
    private static class InsertOnlyHandler extends DelegatingHandler {

        InsertOnlyHandler(ItemStackHandler delegate) {
            super(delegate);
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

    /** Bottom: can only take finished items out. */
    private class ExtractOnlyHandler extends DelegatingHandler {

        ExtractOnlyHandler(ItemStackHandler delegate) {
            super(delegate);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return stack;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Only ever hand out what this machine produced: never an input that a hopper
            // just pushed in, and never anything while the conversion is still running.
            if (!isFinishedOutput(slot)) {
                return ItemStack.EMPTY;
            }
            ItemStack extracted = this.delegate.extractItem(slot, amount, simulate);
            if (!simulate && !extracted.isEmpty()) {
                produced[slot] = ItemStack.EMPTY;
                workingTicks[slot] = 0;
            }
            return extracted;
        }
    }
}
