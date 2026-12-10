package com.miseru.callisto.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;

public final class RingFingerBodyPieArtworkBlock extends HorizontalFacingBlock {
    private static final com.mojang.serialization.MapCodec<RingFingerBodyPieArtworkBlock> CODEC =
            createCodec(RingFingerBodyPieArtworkBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<RingFingerBodyPieArtworkBlock> getCodec() {
        return CODEC;
    }

    private static final VoxelShape NORTH_SOUTH_OUTLINE =
            VoxelShapes.cuboid(-2.0D, 0.0D, -0.05D, 3.0D, 5.0D, 1.0D);
    private static final VoxelShape EAST_WEST_OUTLINE =
            VoxelShapes.cuboid(-0.05D, 0.0D, -2.0D, 1.0D, 5.0D, 3.0D);

    public RingFingerBodyPieArtworkBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, net.minecraft.util.math.Direction.NORTH));
    }

    @Override
    protected void appendProperties(StateManager.Builder<net.minecraft.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        boolean widthAlongX = state.get(FACING).getAxis() == net.minecraft.util.math.Direction.Axis.Z;
        for (int vertical = 0; vertical < 5; vertical++) {
            for (int lateral = -2; lateral <= 2; lateral++) {
                BlockPos occupied = pos.add(widthAlongX ? lateral : 0, vertical,
                        widthAlongX ? 0 : lateral);
                if (world.isOutOfHeightLimit(occupied)) return false;
                if (occupied.equals(pos)) continue;
                if (!world.getBlockState(occupied).isReplaceable()) return false;
            }
        }
        return true;
    }

    /**
     * The complete artwork is five blocks wide and five blocks tall.
     * Its outline follows the full model so it can be selected and broken
     * by targeting any visible part, while the decoration itself has no
     * collision volume.
     */
    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos,
                                      net.minecraft.block.ShapeContext context) {
        return state.get(FACING).getAxis() == net.minecraft.util.math.Direction.Axis.Z
                ? NORTH_SOUTH_OUTLINE : EAST_WEST_OUTLINE;
    }
}
