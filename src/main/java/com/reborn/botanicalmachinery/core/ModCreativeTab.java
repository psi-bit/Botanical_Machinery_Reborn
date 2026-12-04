package com.reborn.botanicalmachinery.core;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

/**
 * Creative tab. The tab label is the mod id, so 1.12.2 resolves the title from
 * {@code itemGroup.botanicalmachinery} in {@code lang/*.lang}
 * ("植物机械:重生" / "Botanical Machinery: Reborn").
 *
 * <p>Icon: mechanical runic altar, at the project owner's request (upstream uses
 * the mechanical mana pool).
 *
 * <p>Note: on this toolchain (MCP stable 39) the abstract method inherited from
 * {@code CreativeTabs} is named {@code createIcon()}, not the 1.12.2-era
 * {@code getTabIconItem()} seen in older tutorials.
 */
public class ModCreativeTab extends CreativeTabs {

    public ModCreativeTab() {
        super(BotanicalMachineryReborn.MODID);
    }

    @Nonnull
    @Override
    @SideOnly(Side.CLIENT)
    public ItemStack createIcon() {
        return new ItemStack(Registration.MECHANICAL_RUNIC_ALTAR);
    }
}
