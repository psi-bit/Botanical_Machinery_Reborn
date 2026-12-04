package com.reborn.botanicalmachinery.blocks;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.blocks.base.BlockBase;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalRunicAltar;
import com.reborn.botanicalmachinery.core.BlockProtection;
import com.reborn.botanicalmachinery.core.GuiHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mechanical Runic Altar: frame-style block that runs the rune altar table, emits
 * redstone 15 while crafting and pushes its output out of the bottom.
 */
public class BlockMechanicalRunicAltar extends BlockBase {

    public BlockMechanicalRunicAltar() {
        super(false);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileMechanicalRunicAltar();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        // A spark must be placeable on this block, otherwise it can never receive mana.
        if (shouldDeferToItem(player, hand)) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(BotanicalMachineryReborn.instance, GuiHandler.MECHANICAL_RUNIC_ALTAR,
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

    // --- redstone -----------------------------------------------------------

    @Override
    public boolean canProvidePower(@Nonnull IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(@Nonnull IBlockState state, @Nonnull IBlockAccess world,
                            @Nonnull BlockPos pos, @Nonnull EnumFacing side) {
        return isCrafting(world, pos) ? 15 : 0;
    }

    @Override
    public int getStrongPower(@Nonnull IBlockState state, @Nonnull IBlockAccess world,
                              @Nonnull BlockPos pos, @Nonnull EnumFacing side) {
        return isCrafting(world, pos) ? 15 : 0;
    }

    private static boolean isCrafting(IBlockAccess world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileMechanicalRunicAltar
                && ((TileMechanicalRunicAltar) tile).getProgress() > 0;
    }

    /**
     * Deliberately no drops: materials and finished runes are lost with the block, per
     * the machine's design. Mana is gone as well, which is why interrupting a craft
     * never refunds anything.
     */
    @Override
    public void breakBlock(World world, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileMechanicalRunicAltar) {
            ((TileMechanicalRunicAltar) tile).clearContents();
        }
        super.breakBlock(world, pos, state);
    }
}
