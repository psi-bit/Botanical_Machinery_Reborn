package com.reborn.botanicalmachinery.blocks.tiles;

import com.google.common.base.Predicates;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import vazkii.botania.api.mana.IManaPool;
import vazkii.botania.api.mana.IManaReceiver;
import vazkii.botania.api.mana.spark.ISparkAttachable;
import vazkii.botania.api.mana.spark.ISparkEntity;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Shared plumbing for the mana machines: a mana buffer, the Botania interfaces that
 * make sparks able to attach and feed them, and the "someone has the GUI open" guard.
 *
 * <p>Botania only considers a block for spark traffic when its tile entity implements
 * {@link ISparkAttachable} (which extends {@link IManaReceiver}), so both interfaces are
 * implemented here rather than on the concrete machines.
 */
public abstract class TileManaMachine extends TileEntity implements ITickable, IManaPool,
        ISparkAttachable, IGuiUsers {

    private static final String TAG_MANA = "Mana";

    /** Ticks between block updates; the GUI only needs a few mana refreshes per second. */
    private static final int SYNC_INTERVAL = 10;

    protected final int manaCap;
    protected int mana;

    private final Set<UUID> users = new HashSet<>();

    private int syncTimer;

    protected TileManaMachine(int manaCap) {
        this.manaCap = manaCap;
    }

    public int getMana() {
        return this.mana;
    }

    @Override
    public int getCurrentMana() {
        return this.mana;
    }

    public int getManaCap() {
        return this.manaCap;
    }

    public boolean hasMana(int amount) {
        return this.mana >= amount;
    }

    /**
     * @return true when the mana was there and has been taken.
     */
    protected boolean useMana(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (this.mana < amount) {
            return false;
        }
        this.mana -= amount;
        // Push the new value to the client right away: the GUI mana bar has to react in
        // the same tick the machine pays for a craft.
        this.sync();
        return true;
    }

    // --- IManaReceiver ------------------------------------------------------

    @Override
    public boolean isFull() {
        return this.mana >= this.manaCap;
    }

    @Override
    public void recieveMana(int amount) {
        if (amount == 0) {
            return;
        }
        int before = this.mana;
        this.mana = Math.max(0, Math.min(this.manaCap, this.mana + amount));
        if (this.mana != before) {
            // Same as useMana: sync immediately so the bar tracks the sparks live.
            this.sync();
        }
    }

    @Override
    public boolean canRecieveManaFromBursts() {
        return true;
    }

    // --- IManaPool ----------------------------------------------------------

    /**
     * The mechanical machines are mana <em>sinks</em>: they buffer mana to work and never
     * feed it back into the network. {@code false} here is what removes the old
     * "push mana out through a spark" behaviour — mana only ever flows in.
     */
    @Override
    public boolean isOutputtingPower() {
        return false;
    }

    @Nullable
    @Override
    public net.minecraft.item.EnumDyeColor getColor() {
        return null;
    }

    @Override
    public void setColor(net.minecraft.item.EnumDyeColor color) {
        // No colour variant for the mechanical machines.
    }

    // --- ISparkAttachable ---------------------------------------------------

    @Override
    public boolean canAttachSpark(ItemStack stack) {
        return true;
    }

    /**
     * No-op on purpose — this mirrors {@code TilePool}.
     *
     * <p>Caching the spark in a field looks natural but breaks in two ways: the field is
     * not part of the saved data, so after a chunk reload the block would accept a second
     * spark, and if the spark dies (killed by a player, or the block under it removed) the
     * stale reference keeps {@link #getAttachedSpark()} non-null forever, so no new spark
     * can ever be placed and the machine silently stops receiving mana.
     */
    @Override
    public void attachSpark(ISparkEntity entity) {
        // Intentionally empty; see getAttachedSpark().
    }

    @Override
    public int getAvailableSpaceForMana() {
        return Math.max(0, this.manaCap - this.mana);
    }

    /** Resolved on demand from the block space above, exactly like the real mana pool. */
    @Nullable
    @Override
    public ISparkEntity getAttachedSpark() {
        if (this.world == null) {
            return null;
        }
        List<Entity> sparks = this.world.getEntitiesWithinAABB(Entity.class,
                new AxisAlignedBB(this.pos.up(), this.pos.up().add(1, 1, 1)),
                Predicates.instanceOf(ISparkEntity.class));
        return sparks.size() == 1 ? (ISparkEntity) sparks.get(0) : null;
    }

    /**
     * Must mirror {@code TilePool}: it returns {@code false} no matter how full the pool is.
     *
     * <p>Returning {@code true} here means "stop sending me mana", which is why these
     * machines used to receive nothing from a dispersive spark: {@code EntitySpark} asks
     * this question before every transfer. Fullness is already communicated by
     * {@link #isFull()} and {@link #getAvailableSpaceForMana()}, so there is no need to
     * gate it here.
     */
    @Override
    public boolean areIncomingTranfersDone() {
        return false;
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

    // --- syncing ------------------------------------------------------------

    protected void sync() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            this.world.notifyBlockUpdate(this.pos, this.world.getBlockState(this.pos),
                    this.world.getBlockState(this.pos), 3);
        }
    }

    @Override
    public void update() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        if (++this.syncTimer >= SYNC_INTERVAL) {
            this.syncTimer = 0;
            this.sync();
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        tag.setInteger(TAG_MANA, this.mana);
        return tag;
    }

    /**
     * Deliberately does <em>not</em> call {@code super.handleUpdateTag}, which would run
     * {@link TileEntity#readFromNBT}.
     *
     * <p>In 1.12.2 {@code TileEntity#getUpdateTag} only writes {@code id/x/y/z} (it does not
     * call {@code writeToNBT}), so the packet never carries the inventory. Calling
     * {@code readFromNBT} on it therefore did
     * {@code inventory.deserializeNBT(emptyTag)} on every sync — wiping the client side
     * inventory every 10 ticks and making the output slot flash. Item contents travel
     * through the normal container slot packets instead, exactly like a vanilla chest.
     */
    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        this.mana = tag.getInteger(TAG_MANA);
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
        this.mana = compound.getInteger(TAG_MANA);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger(TAG_MANA, this.mana);
        return compound;
    }
}
