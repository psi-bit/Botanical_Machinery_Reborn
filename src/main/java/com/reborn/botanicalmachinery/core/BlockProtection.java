package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.blocks.tiles.IGuiUsers;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/**
 * Blocks refused while a player has the machine's GUI open.
 *
 * <p>1.12.2 has no built-in "in use" flag (that arrives with menus in 1.14), so the
 * tile entity keeps the set of viewers itself and this helper turns that into a message
 * plus a cancelled break.
 */
public final class BlockProtection {

    public static final String KEY_IN_USE = "message.botanicalmachinery.in_use";

    private BlockProtection() {
    }

    public static boolean isLocked(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof IGuiUsers && ((IGuiUsers) tile).isInUse();
    }

    /** @return true when the block may be removed. */
    public static boolean allowBreak(World world, BlockPos pos, EntityPlayer player) {
        if (!isLocked(world, pos)) {
            return true;
        }
        if (!world.isRemote && player != null) {
            Block block = world.getBlockState(pos).getBlock();
            player.sendStatusMessage(new TextComponentTranslation(KEY_IN_USE,
                    new TextComponentTranslation(block.getTranslationKey() + ".name")), true);
        }
        return false;
    }
}
