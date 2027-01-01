package com.extractmaps.bigfatmod.machine;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A low panel. Those side by side lose the edge between them and work as one. */
public class SolarPanelBlock extends DeviceBlock {
	public static final Map<Direction, BooleanProperty> JOINED = Map.of(
		Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST
	);
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0);

	public SolarPanelBlock(BlockBehaviour.Properties properties) {
		super(Device.SOLAR_PANEL, SolarPanelBlockEntity::new, properties);
		BlockState state = this.stateDefinition.any();
		for (BooleanProperty side : JOINED.values()) {
			state = state.setValue(side, false);
		}

		this.registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState();
		for (Map.Entry<Direction, BooleanProperty> side : JOINED.entrySet()) {
			state = state.setValue(side.getValue(), context.getLevel().getBlockState(context.getClickedPos().relative(side.getKey())).is(this));
		}

		return state;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighborState, RandomSource random
	) {
		return side.getAxis().isHorizontal() ? state.setValue(JOINED.get(side), neighborState.is(this)) : state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
