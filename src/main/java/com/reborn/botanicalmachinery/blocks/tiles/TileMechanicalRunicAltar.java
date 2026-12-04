package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.recipe.RecipeRuneAltar;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Mechanical Runic Altar.
 *
 * <p>Buffers 100,000 mana, accepts it from sparks / other mods, and turns the rune altar
 * recipe table ({@code BotaniaAPI.runeAltarRecipes}) into an automated machine:
 * 16 input slots, 16 output slots, six seconds per craft, redstone 15 while crafting.
 *
 * <p>Matching: several runes can share the same ingredients, so the machine picks by
 * category — mana rune first, then seasonal, then the seven deadly sins, then the basic
 * runes (the order requested for this port).
 *
 * <p><b>Settlement.</b> Like a crafting table, a rune is paid for once: every ingredient
 * and the whole mana price are taken in the tick the craft starts, and the finished rune
 * is stored in {@link PendingCraft} — and therefore in NBT — at that same moment. The six
 * seconds that follow are only the animation. If the mana is short, or no output slot can
 * take the rune, nothing starts and nothing is taken.
 */
public class TileMechanicalRunicAltar extends TileManaMachine {

    public static final int CAPACITY = 100_000;

    public static final int INPUT_SLOTS = 16;
    public static final int OUTPUT_SLOTS = 16;
    public static final int SLOT_COUNT = INPUT_SLOTS + OUTPUT_SLOTS;

    /** Six seconds at 20 ticks per second. */
    public static final int MAX_PROGRESS = 120;

    private static final String TAG_INVENTORY = "Inventory";

    /** Mana per craft, keyed by rune category (values from the design document). */
    private static final int COST_BASIC = 5_200;
    private static final int COST_SEASONAL = 8_000;
    private static final int COST_MANA = 8_000;
    private static final int COST_SIN = 12_000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public int getSlotLimit(int slot) {
            return slot < INPUT_SLOTS ? 1 : 64;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot >= INPUT_SLOTS) {
                return false;
            }
            return isAnyRecipeIngredient(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileMechanicalRunicAltar.this.markDirty();
        }

        /**
         * Forge 1.12.2's {@code ItemStackHandler#insertItem} ignores
         * {@link #isItemValid}, so automation could otherwise stuff anything into the
         * ingredient grid. Output slots are exempt: they are written by the machine and
         * never exposed to automation.
         */
        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot < INPUT_SLOTS && !this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }
    };

    private final IItemHandler topAccess = new TopAccess(this.inventory);
    private final IItemHandler bottomAccess = new BottomAccess(this.inventory);

    /**
     * The rune this machine already paid for. Ingredients and mana are taken the moment a
     * craft starts, so the finished rune lives here until the six seconds are up. Storing
     * the stack (instead of a recipe reference) also means a chunk reload mid-craft cannot
     * lose it.
     */
    private final PendingCraft pending = new PendingCraft();

    /** Last redstone state pushed to neighbours, so the block only re-notifies on edges. */
    private boolean emitting;

    public TileMechanicalRunicAltar() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public int getProgress() {
        return this.pending.getProgress();
    }

    public int getMaxProgress() {
        return MAX_PROGRESS;
    }

    /** True when the rune is finished but every output slot is occupied. */
    public boolean isOutputBlocked() {
        return this.pending.isBlocked();
    }

    /** Breaking the altar destroys materials and finished runes alike. */
    public void clearContents() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        this.pending.clear();
    }

    // --- recipes ------------------------------------------------------------

    private static boolean isAnyRecipeIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeRuneAltar recipe : BotaniaAPI.runeAltarRecipes) {
            for (Object input : recipe.getInputs()) {
                if (matchesIngredient(input, stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesIngredient(Object input, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (input instanceof String) {
            for (ItemStack ore : OreDictionary.getOres((String) input, false)) {
                if (OreDictionary.itemMatches(ore, stack, false)) {
                    return true;
                }
            }
            return false;
        }
        if (input instanceof ItemStack) {
            return OreDictionary.itemMatches((ItemStack) input, stack, false);
        }
        if (input instanceof Ingredient) {
            return ((Ingredient) input).apply(stack);
        }
        if (input instanceof Item) {
            return stack.getItem() == input;
        }
        return false;
    }

    /**
     * Priority of the rune a recipe produces. Lower wins:
     * 0 mana rune, 1 seasonal, 2 sin, 3 basic, 4 anything else (addon runes).
     */
    private static int priorityOf(ItemStack output) {
        ResourceLocation name = output.getItem().getRegistryName();
        if (name == null || !"botania".equals(name.getNamespace()) || !"rune".equals(name.getPath())) {
            return 4;
        }
        int meta = output.getMetadata();
        if (meta == 8) {
            return 0;
        }
        if (meta >= 4 && meta <= 7) {
            return 1;
        }
        if (meta >= 9) {
            return 2;
        }
        return 3;
    }

    private static int costOf(ItemStack output, RecipeRuneAltar recipe) {
        switch (priorityOf(output)) {
            case 0:
                return COST_MANA;
            case 1:
                return COST_SEASONAL;
            case 2:
                return COST_SIN;
            case 3:
                return COST_BASIC;
            default:
                return recipe.getManaUsage();
        }
    }

    /** Finds the best matching recipe and which input slot feeds each of its ingredients. */
    @Nullable
    private Match findMatch() {
        RecipeRuneAltar best = null;
        int[] bestSlots = null;
        int bestPriority = Integer.MAX_VALUE;

        for (RecipeRuneAltar recipe : BotaniaAPI.runeAltarRecipes) {
            int priority = priorityOf(recipe.getOutput());
            if (priority >= bestPriority) {
                continue;
            }
            int[] slots = matchSlots(recipe);
            if (slots != null) {
                best = recipe;
                bestSlots = slots;
                bestPriority = priority;
            }
        }
        return best == null ? null : new Match(best, bestSlots);
    }

    @Nullable
    private int[] matchSlots(RecipeRuneAltar recipe) {
        List<Object> inputs = recipe.getInputs();
        if (inputs.isEmpty() || inputs.size() > INPUT_SLOTS) {
            return null;
        }
        boolean[] used = new boolean[INPUT_SLOTS];
        int[] slots = new int[inputs.size()];

        for (int i = 0; i < inputs.size(); i++) {
            Object ingredient = inputs.get(i);
            int found = -1;
            for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                if (used[slot]) {
                    continue;
                }
                if (matchesIngredient(ingredient, this.inventory.getStackInSlot(slot))) {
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
            if (this.tryDeliver()) {
                this.updateRedstone();
            }
            // A packet every tick is wasteful; the base class already syncs every 10 ticks
            // and this keeps the GUI bar smooth in between.
            if ((this.world.getTotalWorldTime() & 3L) == 0L) {
                this.sync();
            }
            return;
        }
        this.tryStartCraft();
    }

    /**
     * Starts a craft the way a crafting table works: the mana and every ingredient are
     * taken in the same tick the recipe is found, and the resulting rune is written to
     * {@link PendingCraft} right away — that is the record that it was paid for.
     *
     * <p>Three gates run <em>before</em> anything is taken, in this order: a matching
     * recipe, room for the rune in the output block, and enough mana. Any of them failing
     * means the machine simply waits; no ingredient is eaten and no mana is drained.
     */
    private void tryStartCraft() {
        Match match = this.findMatch();
        if (match == null) {
            return;
        }
        ItemStack output = match.recipe.getOutput().copy();
        if (output.isEmpty()) {
            return;
        }
        if (!MachineStacks.canStore(this.inventory, INPUT_SLOTS, SLOT_COUNT, output)) {
            return;
        }
        int cost = costOf(output, match.recipe);
        // Pay in full or not at all: a partial payment would leave the machine stalled with
        // mana already gone.
        if (!this.useMana(cost)) {
            return;
        }
        for (int slot : match.slots) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
                }
            }
        }
        this.pending.begin(output, MAX_PROGRESS);
        this.sync();
        this.updateRedstone();
    }

    /**
     * Hands the paid-for rune to the output block once the animation is over. If every
     * output slot is full it stays in the buffer — and in NBT — until something makes room,
     * so a finished rune is never destroyed.
     */
    private boolean tryDeliver() {
        if (!this.pending.isReady()) {
            return false;
        }
        if (!MachineStacks.canStore(this.inventory, INPUT_SLOTS, SLOT_COUNT, this.pending.getOutput())) {
            return false;
        }
        MachineStacks.store(this.inventory, INPUT_SLOTS, SLOT_COUNT, this.pending.getOutput());
        this.pending.clear();
        this.sync();
        return true;
    }

    /** Redstone output is 15 while a craft runs; neighbours are told when that flips. */
    private void updateRedstone() {
        boolean now = !this.pending.isEmpty();
        if (now != this.emitting) {
            this.emitting = now;
            if (this.world != null) {
                this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockType(), false);
            }
        }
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

    // --- nbt ----------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.inventory.deserializeNBT(compound.getCompoundTag(TAG_INVENTORY));
        this.pending.readFromNBT(compound);
        // The redstone flag is not saved; infer it so the "signal just ended" notification
        // still fires after a reload.
        this.emitting = !this.pending.isEmpty();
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

    private static final class Match {

        final RecipeRuneAltar recipe;
        final int[] slots;

        Match(RecipeRuneAltar recipe, int[] slots) {
            this.recipe = recipe;
            this.slots = slots;
        }
    }

    /** Top: insert only, into the 16 ingredient slots. */
    private static class TopAccess extends ItemStackHandler {

        private final ItemStackHandler delegate;

        TopAccess(ItemStackHandler delegate) {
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

    /** Bottom: extract only the finished runes. */
    private static class BottomAccess extends ItemStackHandler {

        private final ItemStackHandler delegate;

        BottomAccess(ItemStackHandler delegate) {
            super(OUTPUT_SLOTS);
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return OUTPUT_SLOTS;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.delegate.getStackInSlot(INPUT_SLOTS + slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.delegate.getSlotLimit(INPUT_SLOTS + slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return stack;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return this.delegate.extractItem(INPUT_SLOTS + slot, amount, simulate);
        }
    }
}
