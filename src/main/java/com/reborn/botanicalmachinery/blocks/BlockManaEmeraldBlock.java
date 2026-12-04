package com.reborn.botanicalmachinery.blocks;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

/**
 * Mana Emerald Block — plain storage block.
 *
 * <p>Upstream inlines this as {@code new Block(Properties.create(Material.IRON,
 * MaterialColor.EMERALD).harvestLevel(3).harvestTool(ToolType.PICKAXE)
 * .hardnessAndResistance(5.0F, 6.0F).sound(SoundType.METAL))}. In 1.12.2
 * {@code Block#setSoundType} is protected, so the block needs its own class
 * instead of a configured vanilla instance.
 */
public class BlockManaEmeraldBlock extends Block {

    public BlockManaEmeraldBlock() {
        super(Material.IRON);
        this.setHardness(5.0F);
        this.setResistance(6.0F);
        this.setSoundType(SoundType.METAL);
        this.setHarvestLevel("pickaxe", 3);
        this.setCreativeTab(BotanicalMachineryReborn.CREATIVE_TAB);
    }
}
