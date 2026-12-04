package com.reborn.botanicalmachinery.blocks.tiles;

import com.reborn.botanicalmachinery.core.FlowerKind;
import com.reborn.botanicalmachinery.core.MachineStacks;
import com.reborn.botanicalmachinery.core.PendingCraft;
import com.reborn.botanicalmachinery.core.RecipeInput;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.recipe.RecipePetals;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Mechanical Apothecary.
 *
 * <p>21 slots: 0 is the seed slot, 1..16 the petal ring and 17..20 the output. Water is
 * buffered in a separate 8,000 mB tank that only accepts water and only while there is
 * something to craft with — a dry machine with no petals refuses water on purpose, matching
 * the design document.
 *
 * <p>Recipes come from {@code BotaniaAPI.petalRecipes}. When several recipes share the
 * same petals the functional flower wins over the generating one.
 *
 * <p><b>The seed.</b> Like the original 1.15.2 machine, every flower also costs one seed:
 * slot 0 accepts only seeds, nothing crafts while it is empty, and one seed is consumed per
 * flower. The GUI shows a faded vanilla seed in the empty slot as a hint.
 *
 * <p><b>Settlement.</b> One petal set, one seed and 1,000 mB of water are taken in a single
 * step and the finished flower is recorded in {@link PendingCraft} — and therefore in NBT —
 * in that same step. Not enough water, or no free output slot, means nothing happens at all.
 */
public class TileMechanicalApothecary extends TileEntity implements ITickable, IGuiUsers {

    public static final int SLOT_COUNT = 21;
    public static final int SLOT_EXTRA = 0;
    public static final int INPUT_START = 1;
    public static final int INPUT_END = 17;       // exclusive
    public static final int OUTPUT_START = 17;
    public static final int OUTPUT_END = 21;      // exclusive

    public static final int WATER_CAPACITY = 8_000;
    public static final int WATER_PER_CRAFT = 1_000;
    public static final int CRAFT_TICKS = 20;

    private static final String TAG_INVENTORY = "Inventory";
    private static final String TAG_WATER = "Water";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public int getSlotLimit(int slot) {
            return slot >= OUTPUT_START ? 64 : 1;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot == SLOT_EXTRA) {
                // Slot 0 is the seed slot, exactly like the original machine: petals go into
                // the 4x4 ring, a vanilla (or modded) seed goes here.
                return isSeed(stack);
            }
            if (slot >= OUTPUT_START) {
                return false;
            }
            return isPetalIngredient(stack);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot < OUTPUT_START && !this.isItemValid(slot, stack)) {
                return stack;
            }
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            TileMechanicalApothecary.this.markDirty();
        }
    };

    private final FluidTank tank = new FluidTank(WATER_CAPACITY) {
        @Override
        public boolean canFillFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == FluidRegistry.WATER;
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            // Water is only accepted once there is something to brew with.
            if (!TileMechanicalApothecary.this.hasIngredients()) {
                return 0;
            }
            return super.fill(resource, doFill);
        }
    };

    private final IItemHandler topAccess = new InsertOnly(this.inventory, INPUT_START, OUTPUT_START);
    private final IItemHandler bottomAccess = new OutputOnly(this.inventory);

    private final Set<UUID> users = new HashSet<>();

    /** The already-paid-for flower, waiting for the animation to end. */
    private final PendingCraft pending = new PendingCraft();

    public TileMechanicalApothecary() {
        this.tank.setCanDrain(false);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public IFluidHandler getTank() {
        return this.tank;
    }

    public int getWater() {
        return this.tank.getFluidAmount();
    }

    public int getWaterCapacity() {
        return WATER_CAPACITY;
    }

    public int getProgress() {
        return this.pending.getProgress();
    }

    public int getMaxProgress() {
        return CRAFT_TICKS;
    }

    /** True when the flower is finished but every output slot is occupied. */
    public boolean isOutputBlocked() {
        return this.pending.isBlocked();
    }

    private boolean hasIngredients() {
        // Petals only: a lone seed should not make the machine accept water.
        for (int slot = INPUT_START; slot < OUTPUT_START; slot++) {
            if (!this.inventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The seed consumed by the next craft; one per flower, as in the original. */
    public boolean hasSeed() {
        return !this.inventory.getStackInSlot(SLOT_EXTRA).isEmpty();
    }

    /**
     * Vanilla seeds plus anything registered under the {@code listAllSeeds} ore dictionary
     * (the 1.12.2 counterpart of 1.15's {@code Tags.Items.SEEDS}).
     */
    public static boolean isSeed(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.WHEAT_SEEDS || item == Items.PUMPKIN_SEEDS
                || item == Items.MELON_SEEDS || item == Items.BEETROOT_SEEDS) {
            return true;
        }
        for (ItemStack seed : OreDictionary.getOres("listAllSeeds", false)) {
            if (OreDictionary.itemMatches(seed, stack, false)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPetalIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipePetals recipe : BotaniaAPI.petalRecipes) {
            for (Object input : recipe.getInputs()) {
                if (RecipeInput.matches(input, stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    // --- recipe -------------------------------------------------------------

    @Nullable
    private Found findRecipe() {
        if (!this.hasSeed()) {
            return null; // the original machine always needs one seed per flower
        }
        Found best = null;
        int bestPriority = Integer.MAX_VALUE;

        for (RecipePetals recipe : BotaniaAPI.petalRecipes) {
            ItemStack output = recipe.getOutput();
            if (output.isEmpty()) {
                continue;
            }
            int priority = FlowerKind.priority(output);
            if (priority >= bestPriority) {
                continue;
            }
            // Petal ring only: slot 0 is the seed, not an ingredient.
            int[] slots = RecipeInput.assignSlots(recipe.getInputs(), this.inventory, INPUT_START, OUTPUT_START);
            if (slots == null) {
                continue;
            }
            best = new Found(recipe, slots, output.copy());
            bestPriority = priority;
        }
        return best;
    }

    // --- ticking ------------------------------------------------------------

    @Override
    public void update() {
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
     * Settles one flower in a single step. The water, the petals and the result are
     * decided together: if the tank is short, or no output slot can take the flower, the
     * machine does nothing and keeps everything it had.
     */
    private void startCraft() {
        if (this.tank.getFluidAmount() < WATER_PER_CRAFT) {
            return;
        }
        Found found = this.findRecipe();
        if (found == null) {
            return;
        }
        if (!MachineStacks.canStore(this.inventory, OUTPUT_START, OUTPUT_END, found.output)) {
            return;
        }
        this.tank.drain(WATER_PER_CRAFT, true);
        // One seed per flower, taken together with the petals in the same settlement.
        ItemStack seed = this.inventory.getStackInSlot(SLOT_EXTRA);
        if (!seed.isEmpty()) {
            seed.shrink(1);
            if (seed.isEmpty()) {
                this.inventory.setStackInSlot(SLOT_EXTRA, ItemStack.EMPTY);
            }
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
        this.pending.begin(found.output, CRAFT_TICKS);
        this.sync();
    }

    /** Delivers the paid-for flower once the animation is over and a slot is free. */
    private boolean tryDeliver() {
        if (!this.pending.isReady()) {
            return false;
        }
        if (!MachineStacks.canStore(this.inventory, OUTPUT_START, OUTPUT_END, this.pending.getOutput())) {
            return false;
        }
        MachineStacks.store(this.inventory, OUTPUT_START, OUTPUT_END, this.pending.getOutput());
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
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return facing != null && facing.getAxis().isHorizontal();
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
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            if (facing != null && facing.getAxis().isHorizontal()) {
                return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(this.tank);
            }
            return null;
        }
        return super.getCapability(capability, facing);
    }

    // --- gui users ----------------------------------------------------------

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

    // --- drops --------------------------------------------------------------

    public void clearContents() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            this.inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        this.tank.setFluid(null);
        this.pending.clear();
    }

    // --- syncing ------------------------------------------------------------

    private void sync() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            this.world.notifyBlockUpdate(this.pos, this.world.getBlockState(this.pos),
                    this.world.getBlockState(this.pos), 3);
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        tag.setInteger(TAG_WATER, this.tank.getFluidAmount());
        this.pending.writeSync(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        // Not calling super: that would readFromNBT and wipe the client inventory.
        this.tank.setFluid(new FluidStack(FluidRegistry.WATER, tag.getInteger(TAG_WATER)));
        this.pending.readSync(tag);
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1, this.getUpdateTag());
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager net, @Nonnull SPacketUpdateTileEntity packet) {
        this.handleUpdateTag(packet.getNbtCompound());
    }

    // --- nbt ----------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.inventory.deserializeNBT(compound.getCompoundTag(TAG_INVENTORY));
        int water = compound.getInteger(TAG_WATER);
        this.tank.setFluid(water > 0 ? new FluidStack(FluidRegistry.WATER, water) : null);
        this.pending.readFromNBT(compound);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag(TAG_INVENTORY, this.inventory.serializeNBT());
        compound.setInteger(TAG_WATER, this.tank.getFluidAmount());
        this.pending.writeToNBT(compound);
        return compound;
    }

    // --- helpers ------------------------------------------------------------

    private static final class Found {

        final RecipePetals recipe;
        final int[] slots;
        final ItemStack output;

        Found(RecipePetals recipe, int[] slots, ItemStack output) {
            this.recipe = recipe;
            this.slots = slots;
            this.output = output;
        }
    }

    private static class InsertOnly extends ItemStackHandler {

        private final ItemStackHandler delegate;
        private final int from;
        private final int to;

        InsertOnly(ItemStackHandler delegate, int from, int to) {
            super(to - from);
            this.delegate = delegate;
            this.from = from;
            this.to = to;
        }

        @Override
        public int getSlots() {
            return this.to - this.from;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.delegate.getStackInSlot(this.from + slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.delegate.getSlotLimit(this.from + slot);
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return this.delegate.isItemValid(this.from + slot, stack);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return this.delegate.insertItem(this.from + slot, stack, simulate);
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
            super(OUTPUT_END - OUTPUT_START);
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return OUTPUT_END - OUTPUT_START;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return this.delegate.getStackInSlot(OUTPUT_START + slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return this.delegate.getSlotLimit(OUTPUT_START + slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return stack;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return this.delegate.extractItem(OUTPUT_START + slot, amount, simulate);
        }
    }
}
