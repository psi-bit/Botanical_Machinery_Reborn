package com.reborn.botanicalmachinery.blocks.tiles;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Implemented by every tile entity that opens a GUI, so breaking the block can be
 * refused while somebody is looking at it.
 */
public interface IGuiUsers {

    boolean isInUse();

    void openGui(EntityPlayer player);

    void closeGui(EntityPlayer player);
}
