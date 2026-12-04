package com.reborn.botanicalmachinery.blocks;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import com.reborn.botanicalmachinery.blocks.tiles.TileMechanicalDaisy;
import com.reborn.botanicalmachinery.core.GuiHandler;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mechanical Daisy — processes up to eight blocks in a single block space.
 *
 * <p>The only machine without a facing state (upstream extends {@code Block}
 * directly and never adds one), so it does not use {@code BlockBase}.
 *
 * <p>Two different boxes are needed here, unlike the frame machines: the visible
 * model is a 16x16 plate plus the flower, while only the plate and the pedestal
 * should be solid. Upstream expresses this with {@code SHAPE} (selection) and
 * {@code COLLISION_SHAPE}; in 1.12.2 that maps to {@code getBoundingBox} and
 * {@code getCollisionBoundingBox} respectively.
 */
public class BlockMechanicalDaisy extends Block {

    /** Model extents: 16x16 plate, flower reaches y = 11.4px. */
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 11.4D / 16.0D, 1.0D);

    /** Collision: 2px plate + 1px pedestal, so players can stand next to the flower. */
    private static final AxisAlignedBB COLLISION_SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 3.0D / 16.0D, 1.0D);

    public BlockMechanicalDaisy() {
        super(Material.ROCK);
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setSoundType(SoundType.STONE);
        this.setLightOpacity(0);
        this.setCreativeTab(BotanicalMachineryReborn.CREATIVE_TAB);
    }

    // --- tile entity --------------------------------------------------------

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileMechanicalDaisy();
    }

    // --- interaction --------------------------------------------------------

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(BotanicalMachineryReborn.instance, GuiHandler.MECHANICAL_DAISY,
                    world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public boolean removedByPlayer(@Nonnull IBlockState state, World world, @Nonnull BlockPos pos,
                                   @Nonnull EntityPlayer player, boolean willHarvest) {
        if (!com.reborn.botanicalmachinery.core.BlockProtection.allowBreak(world, pos, player)) {
            return false;
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileMechanicalDaisy) {
            // Materials and finished products are destroyed with the block by design.
            ((TileMechanicalDaisy) tile).clearContents();
        }
        super.breakBlock(world, pos, state);
    }

    // --- shapes -------------------------------------------------------------

    @Nonnull
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return COLLISION_SHAPE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    /** Replaces upstream's {@code RenderTypeLookup.setRenderLayer(..., getCutout())}. */
    @Override
    public net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return net.minecraft.util.BlockRenderLayer.CUTOUT;
    }
}
