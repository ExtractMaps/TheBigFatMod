package com.extractmaps.bigfatmod.fluid;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.tech.RotationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/** Takes fluid from behind it and pushes it out in front, while a shaft in one of its other sides turns it. */
public class PumpBlock extends RotationBlock implements FluidConnector {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public PumpBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** It pushes away from the player. Sneaking turns it around. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction look = context.getNearestLookingDirection();
		return this.defaultBlockState().setValue(FACING, context.isSecondaryUseActive() ? look.getOpposite() : look);
	}

	@Override
	public boolean joins(BlockState state, Direction side) {
		return side.getAxis() == state.getValue(FACING).getAxis();
	}

	/** Only the pump itself moves fluid past it. */
	@Override
	public boolean letsThrough(BlockState state, Direction side) {
		return false;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PumpBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel serverLevel
			? createTickerHelper(type, ModBlockEntities.PUMP, (l, pos, s, pump) -> pump.serverTick(serverLevel))
			: null;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
