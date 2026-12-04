package com.reborn.botanicalmachinery.blocks.base;

import com.reborn.botanicalmachinery.BotanicalMachineryReborn;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import vazkii.botania.common.item.ModItems;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Base class for every machine in the mod.
 *
 * <p>Upstream ({@code de.melanx.botanicalmachinery.blocks.base.BlockBase}) extends
 * {@code Block}, adds a {@code HORIZONTAL_FACING} state, and renders a 1px
 * hollow frame around the machine model. In 1.12.2:
 *
 * <ul>
 *   <li>{@link BlockHorizontal} already provides the horizontal {@code facing}
 *       property plus rotation/mirror handling, so it replaces the hand-rolled
 *       state container.</li>
 *   <li>There is no separate "render shape": the frame look comes purely from the
 *       JSON model, while collision/selection comes from the block's AABB. The
 *       frame spans the whole 16x16x16 cube on every face, so the default
 *       full-cube AABB is already the correct hitbox for both full and
 *       frame-style machines.</li>
 *   <li>{@code fullCube} only decides opacity/culling, matching upstream's
 *       {@code variableOpacity()} + {@code isTransparent()} behaviour.</li>
 * </ul>
 *
 * <p>GUI / tile entity / comparator logic is intentionally absent in this stage.
 */
public abstract class BlockBase extends BlockHorizontal {

    /** Same frame outline as upstream's {@code BlockBase.FRAME_SHAPE}, as a single AABB. */
    public static final AxisAlignedBB FRAME_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);

    private final boolean fullCube;

    /**
     * Whether the right-click must be left to the held item instead of opening the GUI.
     *
     * <p>1.12.2 runs {@code Block#onBlockActivated} <em>before</em> {@code Item#onItemUse},
     * so a machine that always returns {@code true} there can never have a Botania spark
     * placed on it — and a machine without a spark receives no mana at all, which looks
     * exactly like "this block refuses mana". Botania's own mana pool has no
     * {@code onBlockActivated} at all for the same reason.
     */
    protected static boolean shouldDeferToItem(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        return player.isSneaking()
                || (!held.isEmpty() && held.getItem() == ModItems.spark);
    }

    public BlockBase(boolean fullCube) {
        super(Material.ROCK);
        this.fullCube = fullCube;
        this.setHardness(2.0F);
        this.setResistance(10.0F);
        this.setSoundType(SoundType.STONE);
        this.setCreativeTab(BotanicalMachineryReborn.CREATIVE_TAB);
        if (!fullCube) {
            // Upstream calls variableOpacity() + isTransparent(), which in 1.12.2
            // maps to "not opaque" plus zero light opacity so the inner model is
            // lit like an entity rather than a solid block.
            this.setLightOpacity(0);
        }
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY,
                                            float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        // Same semantics as upstream: the model's front faces the player who placed it.
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Nonnull
    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Nonnull
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, net.minecraft.world.IBlockAccess source, BlockPos pos) {
        return FRAME_AABB;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, net.minecraft.world.IBlockAccess worldIn, BlockPos pos) {
        return FRAME_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return this.fullCube;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return this.fullCube;
    }

    /**
     * Replaces upstream's {@code RenderTypeLookup.setRenderLayer(...)}: in 1.12.2
     * the render layer is a property of the block itself. Frame machines are cutout,
     * the batteries are solid.
     */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return this.fullCube ? BlockRenderLayer.SOLID : BlockRenderLayer.CUTOUT;
    }

    public boolean isFullCube() {
        return this.fullCube;
    }
}
