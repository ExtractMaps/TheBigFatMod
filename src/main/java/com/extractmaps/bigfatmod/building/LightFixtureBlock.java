package com.extractmaps.bigfatmod.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A flat lamp on any side of a block. Redstone turns it off. The one with a sensor is only on while it is dark outside or there is no sky. */
public class LightFixtureBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final int INTERVAL = 40;
	private static final int DARK = 7;

	private final boolean sensor;

	public LightFixtureBlock(boolean sensor, BlockBehaviour.Properties properties) {
		super(properties);
		this.sensor = sensor;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(LIT, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	private boolean shines(Level level, BlockPos pos) {
		return !level.hasNeighborSignal(pos) && (!this.sensor || level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken() <= DARK);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(LIT, this.shines(context.getLevel(), context.getClickedPos()));
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (this.sensor && !oldState.is(this)) {
			level.scheduleTick(pos, this, INTERVAL);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		this.update(state, level, pos);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (this.sensor) {
			this.update(state, level, pos);
			level.scheduleTick(pos, this, INTERVAL);
		}
	}

	private void update(BlockState state, Level level, BlockPos pos) {
		boolean shines = this.shines(level, pos);
		if (!level.isClientSide() && state.getValue(LIT) != shines) {
			level.setBlock(pos, state.setValue(LIT, shines), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case UP -> Block.box(2, 0, 2, 14, 2, 14);
			case DOWN -> Block.box(2, 14, 2, 14, 16, 14);
			case NORTH -> Block.box(2, 2, 14, 14, 14, 16);
			case SOUTH -> Block.box(2, 2, 0, 14, 14, 2);
			case WEST -> Block.box(14, 2, 2, 16, 14, 14);
			case EAST -> Block.box(0, 2, 2, 2, 14, 14);
		};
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
