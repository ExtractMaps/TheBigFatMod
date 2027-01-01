package com.extractmaps.bigfatmod.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Shows how full it is, and joins up with batteries of its kind above and below. */
public class BatteryBlock extends DeviceBlock {
	public static final int MAX_CHARGE = 4;
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
	public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, MAX_CHARGE);

	public BatteryBlock(Device device, BlockBehaviour.Properties properties) {
		super(device, BatteryBlockEntity::new, properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(UP, false).setValue(DOWN, false).setValue(CHARGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(UP, DOWN, CHARGE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		return this.defaultBlockState()
			.setValue(UP, context.getLevel().getBlockState(pos.above()).is(this))
			.setValue(DOWN, context.getLevel().getBlockState(pos.below()).is(this));
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighborState, RandomSource random
	) {
		return switch (side) {
			case UP -> state.setValue(UP, neighborState.is(this));
			case DOWN -> state.setValue(DOWN, neighborState.is(this));
			default -> state;
		};
	}

	/** From 0 when empty to 15 when full. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof BatteryBlockEntity battery ? Mth.ceil(battery.stored() * 15.0 / battery.capacity()) : 0;
	}
}
