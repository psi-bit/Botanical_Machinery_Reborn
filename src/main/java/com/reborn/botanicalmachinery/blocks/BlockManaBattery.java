package com.reborn.botanicalmachinery.blocks;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.blocks.base.BlockBase;
import com.reborn.botanicalmachinery.blocks.tiles.TileManaBattery;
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
 * Mana Battery — stores sixteen million mana (a Botania pool holds one million).
 *
 * <p>Unlike the other machines this one is a full cube (upstream calls {@code super(true)}),
 * so it is opaque and culls its neighbours normally. The creative variant is a fixed
 * 5,000,000 mana source and shares the tile entity; the tile reads the variant from the
 * block state.
 */
public class BlockManaBattery extends BlockBase {

    public final Variant variant;

    public BlockManaBattery(Variant variant) {
        super(true);
        this.variant = variant;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileManaBattery();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        // Sparks are allowed on the battery, so the item must get the click first.
        if (shouldDeferToItem(player, hand)) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(BotanicalMachineryReborn.instance, GuiHandler.MANA_BATTERY,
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

    @Override
    public void breakBlock(World world, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileManaBattery) {
            ((TileManaBattery) tile).clearContents();
        }
        super.breakBlock(world, pos, state);
    }

    public enum Variant {
        NORMAL,
        CREATIVE
    }
}
