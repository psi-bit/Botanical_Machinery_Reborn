package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.recipe.RecipeManaInfusion;
import vazkii.botania.common.block.ModBlocks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mechanical Mana Pool.
 *
 * <p>Buffers 100,000 mana, exposed to Botania sparks through {@link TileManaMachine},
 * and runs the very same recipe table the real mana pool uses
 * ({@code BotaniaAPI.manaInfusionRecipes}), including the alchemy and conjuration
 * variants that need a catalyst in the lower slot.
 *
 * <p>Slots (mirrors upstream): 0 = catalyst, 1 = input, 2 = output. Items come in from
 * the top and leave through the bottom; the four sides carry no item access at all, they
 * are there for other mods to push mana in.
 *
 * <p><b>Settlement.</b> One input item is converted per tick and the whole price — the
 * item plus {@code manaToConsume} — is taken in the same tick the recipe is found. Insufficient
 * mana means nothing happens at all, and a full output slot means nothing happens at all;
 * the finished stack is parked in {@link PendingCraft} (and thus in NBT) between payment
 * and delivery, so a chunk reload can never eat it.
 */
public class TileMechanicalManaPool extends TileManaMachine {

    public static final int CAPACITY = 100_000;

    public static final int SLOT_CATALYST = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;

    private static final String TAG_INVENTORY = "Inventory";

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_OUTPUT ? 64 : 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot == SLOT_CATALYST) {
                return isCatalyst(stack);
            }
            if (slot == SLOT_INPUT) {
                return findRecipe(stack, ItemStack.EMPTY) != null || findRecipe(stack, this.getStackInSlot(SLOT_CATALYST)) != null;
            }
            // The output slot accepts everything so the machine itself can write into it;
            // players are blocked by the GUI slot, automation by the side handlers.
            return slot == SLOT_OUTPUT;
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileMechanicalManaPool.this.markDirty();
        }

        /**
         * Forge 1.12.2's {@code ItemStackHandler#insertItem} does <strong>not</strong>
         * consult {@link #isItemValid} — it was only added in 1.13+. Without this override
         * a hopper could push anything into the catalyst slot. The output slot stays open
         * so the machine itself can write its product.
         */
        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot != SLOT_OUTPUT && !this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }
    };

    private final IItemHandler topAccess = new TopAccess(this.inventory);
    private final IItemHandler bottomAccess = new BottomAccess(this.inventory);

    /** The already-paid-for product, waiting to be dropped into the output slot. */
    private final PendingCraft pending = new PendingCraft();

    public TileMechanicalManaPool() {
        super(CAPACITY);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    // --- recipes ------------------------------------------------------------

    public static boolean isCatalyst(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == Item.getItemFromBlock(ModBlocks.alchemyCatalyst)
                || item == Item.getItemFromBlock(ModBlocks.conjurationCatalyst);
    }

    /**
     * Catalyst recipes win over plain ones, exactly like the real pool: with an alchemy
     * catalyst in place the block turns into its alchemy result instead of the plain
     * infusion result.
     */
    @Nullable
    public static RecipeManaInfusion findRecipe(ItemStack input, ItemStack catalyst) {
        if (input.isEmpty()) {
            return null;
        }
        RecipeManaInfusion plain = null;
        RecipeManaInfusion withCatalyst = null;

        for (RecipeManaInfusion recipe : BotaniaAPI.manaInfusionRecipes) {
            if (!recipe.matches(input)) {
                continue;
            }
            IBlockState required = recipe.getCatalyst();
            if (required == null || required.getBlock() == Blocks.AIR) {
                if (plain == null) {
                    plain = recipe;
                }
            } else if (!catalyst.isEmpty() && Item.getItemFromBlock(required.getBlock()) == catalyst.getItem()) {
                if (withCatalyst == null) {
                    withCatalyst = recipe;
                }
            }
        }
        return withCatalyst != null ? withCatalyst : plain;
    }

    public boolean isValidInput(ItemStack stack) {
        return findRecipe(stack, this.inventory.getStackInSlot(SLOT_CATALYST)) != null
                || findRecipe(stack, ItemStack.EMPTY) != null;
    }

    // --- ticking ------------------------------------------------------------

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }

        // A finished infusion gets handed out first; one craft per tick at most.
        if (!this.pending.isEmpty()) {
            this.pending.advance();
            this.tryDeliver();
            return;
        }

        this.tryCraft();
    }

    /**
     * Performs one complete, atomic infusion: find the recipe, make sure the result fits in
     * the output slot, make sure the mana is there, then take the item and the mana in the
     * same step and record the result. Any failed check aborts before anything is consumed,
     * so a machine that cannot finish is a machine that does nothing.
     */
    private void tryCraft() {
        ItemStack input = this.inventory.getStackInSlot(SLOT_INPUT);
        if (input.isEmpty()) {
            return;
        }

        RecipeManaInfusion recipe = findRecipe(input, this.inventory.getStackInSlot(SLOT_CATALYST));
        if (recipe == null) {
            return;
        }

        ItemStack output = recipe.getOutput().copy();
        if (output.isEmpty()) {
            return;
        }
        // Output full: do not start, do not charge. The input stays where it is.
        if (!MachineStacks.canStore(this.inventory, SLOT_OUTPUT, SLOT_OUTPUT + 1, output)) {
            return;
        }
        // Not enough mana: useMana() takes nothing when the buffer is short.
        if (!this.useMana(recipe.getManaToConsume())) {
            return;
        }

        ItemStack remaining = input.copy();
        remaining.shrink(1);
        this.inventory.setStackInSlot(SLOT_INPUT, remaining.isEmpty() ? ItemStack.EMPTY : remaining);

        this.pending.begin(output, 0);
        this.markDirty();
        this.tryDeliver();
    }

    /**
     * Moves the paid-for product into the output slot. It stays in the buffer (and in NBT)
     * while the slot is occupied, so it is never dropped on the floor or lost on reload.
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

    /** Mana is lost on break, catalysts are handed back; the input is lost as well. */
    public void dropCatalyst(World world, BlockPos pos) {
        ItemStack catalyst = this.inventory.getStackInSlot(SLOT_CATALYST);
        if (!catalyst.isEmpty()) {
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), catalyst);
            this.inventory.setStackInSlot(SLOT_CATALYST, ItemStack.EMPTY);
        }
        this.inventory.setStackInSlot(SLOT_INPUT, ItemStack.EMPTY);
        this.inventory.setStackInSlot(SLOT_OUTPUT, ItemStack.EMPTY);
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

    // --- GUI ----------------------------------------------------------------

    public int getProgress() {
        return this.pending.getProgress();
    }

    public int getMaxProgress() {
        int total = this.pending.getTotal();
        return total > 0 ? total : 1;
    }

    // --- item handlers ------------------------------------------------------

    /** Top: insert only, and only into the catalyst / input slots. */
    private static class TopAccess extends ItemStackHandler {

        private final ItemStackHandler delegate;

        TopAccess(ItemStackHandler delegate) {
            super(2);
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return 2;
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

    /** Bottom: extract the finished output only. */
    private static class BottomAccess extends ItemStackHandler {

        private final ItemStackHandler delegate;

        BottomAccess(ItemStackHandler delegate) {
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
