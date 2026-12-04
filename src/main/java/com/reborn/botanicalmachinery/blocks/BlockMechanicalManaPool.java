package com.reborn.botanicalmachinery.blocks;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.blocks.base.BlockBase;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalManaPool;
import com.reborn.botanicalmachinery.core.BlockProtection;
import com.reborn.botanicalmachinery.core.GuiHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mechanical Mana Pool: frame-style block that runs the mana infusion table with an
 * internal catalyst slot.
 */
public class BlockMechanicalManaPool extends BlockBase {

    public BlockMechanicalManaPool() {
        super(false);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileMechanicalManaPool();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        // A spark must be placeable on this block, otherwise it can never receive mana.
        if (shouldDeferToItem(player, hand)) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(BotanicalMachineryReborn.instance, GuiHandler.MECHANICAL_MANA_POOL,
                    world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public boolean removedByPlayer(@Nonnull IBlockState state, World world, @Nonnull BlockPos pos,
                                   @Nonnull EntityPlayer player, boolean willHarvest) {
        if (!BlockProtection.allowBreak(world, pos, player)) {
            return false;
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    /** Mana is lost with the block; catalysts are handed back, input and output are not. */
    @Override
    public void breakBlock(World world, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileMechanicalManaPool) {
            ((TileMechanicalManaPool) tile).dropCatalyst(world, pos);
        }
        super.breakBlock(world, pos, state);
    }
}
