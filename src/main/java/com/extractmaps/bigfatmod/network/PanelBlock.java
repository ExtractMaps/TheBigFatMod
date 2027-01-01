package com.extractmaps.bigfatmod.network;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A flat device on any side of a block. Only its back is part of the network. */
public class PanelBlock extends NetworkBlock {
	/** Where the front points. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	private static final int DEPTH = 3;

	public PanelBlock(BiFunction<BlockPos, BlockState, NetworkDevice> entity, BlockBehaviour.Properties properties) {
		super(entity, properties);
	}

	@Override
	protected EnumProperty<Direction> facing() {
		return FACING;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getClickedFace());
	}

	@Override
	public boolean joinsNetwork(BlockState state, Direction side) {
		return state.getValue(FACING) == side.getOpposite();
	}

	@Override
	protected InteractionResult useItemOn(
		ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult
	) {
		if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof StockDisplayBlockEntity display && display.wants(player)) {
			if (!level.isClientSide()) {
				display.show(stack);
			}

			return InteractionResult.SUCCESS;
		}

		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level.getBlockEntity(pos) instanceof StockDisplayBlockEntity display) {
			if (!level.isClientSide()) {
				display.take(player);
			}

			return InteractionResult.SUCCESS;
		}

		return super.useWithoutItem(state, level, pos, player, hitResult);
	}

	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StockDisplayBlockEntity display) {
			display.add(player);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case UP -> Block.box(0, 0, 0, 16, DEPTH, 16);
			case DOWN -> Block.box(0, 16 - DEPTH, 0, 16, 16, 16);
			case NORTH -> Block.box(0, 0, 16 - DEPTH, 16, 16, 16);
			case SOUTH -> Block.box(0, 0, 0, 16, 16, DEPTH);
			case WEST -> Block.box(16 - DEPTH, 0, 0, 16, 16, 16);
			case EAST -> Block.box(0, 0, 0, DEPTH, 16, 16);
		};
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
