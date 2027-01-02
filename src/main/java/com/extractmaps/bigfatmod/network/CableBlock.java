package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Carries the network and power. Only cables with an anchor or a cover have a block entity, because there can be very many of them.
 */
public class CableBlock extends Block implements EntityBlock {
	public enum Kind {
		NETWORK(8),
		SMART(8),
		DENSE(32),
		/** Carries power, but keeps the networks on both sides apart. */
		LINK(0);

		private final int channels;

		Kind(int channels) {
			this.channels = channels;
		}

		public int channels() {
			return this.channels;
		}

		/** How many pixels thinner than a block it is on every side. */
		public int inset() {
			return this == DENSE ? 3 : 5;
		}
	}

	public static final Map<Direction, BooleanProperty> SIDES = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
	/** Whether there is an anchor or a cover on it. */
	public static final BooleanProperty FITTED = BooleanProperty.create("fitted");
	/** How many of its lights are on. */
	public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, 4);

	private final Kind kind;
	private final @Nullable DyeColor color;
	/** By which sides have an arm, and then which of those are thin. */
	private final Map<Integer, VoxelShape> shapes = new ConcurrentHashMap<>();

	public CableBlock(Kind kind, @Nullable DyeColor color, BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
		this.color = color;
		BlockState state = this.stateDefinition.any().setValue(FITTED, false);
		for (BooleanProperty side : SIDES.values()) {
			state = state.setValue(side, false);
		}

		this.registerDefaultState(state.trySetValue(LOAD, 0));
	}

	/** An arm is as thin as the cable on its other end. */
	private VoxelShape shapeOf(int key) {
		int low = this.kind.inset();
		int high = 16 - low;
		VoxelShape shape = Block.box(low, low, low, high, high, high);
		for (Direction side : Direction.values()) {
			if ((key >> side.ordinal() & 1) != 0) {
				double a = (key >> side.ordinal() + 6 & 1) != 0 ? Kind.NETWORK.inset() : low;
				double b = 16 - a;
				shape = Shapes.or(
					shape,
					Block.box(
						side == Direction.WEST ? 0 : side == Direction.EAST ? high : a,
						side == Direction.DOWN ? 0 : side == Direction.UP ? high : a,
						side == Direction.NORTH ? 0 : side == Direction.SOUTH ? high : a,
						side == Direction.EAST ? 16 : side == Direction.WEST ? low : b,
						side == Direction.UP ? 16 : side == Direction.DOWN ? low : b,
						side == Direction.SOUTH ? 16 : side == Direction.NORTH ? low : b
					)
				);
			}
		}

		return shape.optimize();
	}

	/** Whether the other block is a cable too, but a thinner one. */
	public boolean isThickerThan(BlockState other) {
		return other.getBlock() instanceof CableBlock cable && cable.kind.inset() > this.kind.inset();
	}

	/** Shows how many of its channels are in use. */
	public static class WithLights extends CableBlock {
		public WithLights(Kind kind, BlockBehaviour.Properties properties) {
			super(kind, null, properties);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(LOAD);
		}
	}

	/** Joins both sides only while it is switched on. Redstone does that, and a click swaps which signal means on. */
	public static class Switch extends CableBlock {
		public static final BooleanProperty ON = BooleanProperty.create("on");
		/** Whether it is on without a signal. */
		public static final BooleanProperty INVERTED = BlockStateProperties.INVERTED;

		public Switch(BlockBehaviour.Properties properties) {
			super(Kind.NETWORK, null, properties);
			this.registerDefaultState(this.defaultBlockState().setValue(ON, true).setValue(INVERTED, true));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(ON, INVERTED);
		}

		@Override
		public boolean isOn(BlockState state) {
			return state.getValue(ON);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return super.getStateForPlacement(context).setValue(ON, !context.getLevel().hasNeighborSignal(context.getClickedPos()));
		}

		@Override
		protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
			this.update(state, level, pos);
		}

		private void update(BlockState state, Level level, BlockPos pos) {
			boolean on = level.hasNeighborSignal(pos) != state.getValue(INVERTED);
			if (!level.isClientSide() && level.getBlockState(pos) != state.setValue(ON, on)) {
				level.setBlock(pos, state.setValue(ON, on), Block.UPDATE_CLIENTS);
				level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, on ? 0.6F : 0.5F);
			}
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player.isShiftKeyDown()) {
				return super.useWithoutItem(state, level, pos, player, hit);
			}

			if (!level.isClientSide()) {
				this.update(state.cycle(INVERTED), level, pos);
				player.sendOverlayMessage(Component.translatable("message.bigfatmod.switch_cable." + (state.getValue(INVERTED) ? "with_signal" : "without_signal")));
			}

			return InteractionResult.SUCCESS;
		}
	}

	/** Whether anything gets through it. */
	public boolean isOn(BlockState state) {
		return true;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		SIDES.values().forEach(builder::add);
		builder.add(FITTED);
	}

	public Kind kind() {
		return this.kind;
	}

	/** Null if it joins cables of every colour. */
	public @Nullable DyeColor color() {
		return this.color;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.join(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	/** The state with an arm on every side that has something to join. */
	BlockState join(BlockState state, Level level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			state = state.setValue(SIDES.get(side), this.joins(level, pos, side));
		}

		return state;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighborState, RandomSource random
	) {
		return level instanceof Level full ? state.setValue(SIDES.get(side), this.joins(full, pos, side)) : state;
	}

	private boolean joins(Level level, BlockPos pos, Direction side) {
		BlockPos next = pos.relative(side);
		BlockState state = level.getBlockState(next);
		Direction back = side.getOpposite();
		if (isAnchored(level, pos, side)) {
			return false;
		} else if (state.getBlock() instanceof CableBlock other) {
			return (this.color == null || other.color == null || this.color == other.color) && !isAnchored(level, next, back);
		}

		return this.kind != Kind.LINK && state.getBlock() instanceof NetworkPart part && (part.joinsNetwork(state, back) || state.getBlock() instanceof com.extractmaps.bigfatmod.far.WormholeBlock && state.getValue(PanelBlock.FACING) == back)
			|| state.is(PowerReach.CONDUCTS)
			|| level.getBlockEntity(next) instanceof PowerHolder;
	}

	private static boolean isAnchored(Level level, BlockPos pos, Direction side) {
		return level.getBlockEntity(pos) instanceof CableBlockEntity cable && cable.isAnchored(side);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		// The lights and covers change without changing the network.
		if (level instanceof ServerLevel serverLevel
			&& (!oldState.is(this) || this.isOn(state) != this.isOn(oldState) || SIDES.values().stream().anyMatch(side -> state.getValue(side) != oldState.getValue(side)))) {
			NetworkManager.of(serverLevel).changed(pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		NetworkManager.of(level).changed(pos);
	}

	@Override
	protected InteractionResult useItemOn(
		ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
	) {
		boolean anchor = stack.is(ModItems.CABLE_ANCHOR);
		if (!anchor && !stack.is(ModItems.COVER_PANEL)) {
			return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
		} else if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		if (!state.getValue(FITTED)) {
			level.setBlock(pos, state.setValue(FITTED, true), Block.UPDATE_ALL);
		}

		if (level.getBlockEntity(pos) instanceof CableBlockEntity cable && (anchor ? cable.addAnchor(hitSide(pos, hit)) : cable.addCover(stack))) {
			stack.consume(1, player);
			state.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.7F, 1.2F));
		}

		return InteractionResult.SUCCESS;
	}

	/** The arm that was clicked, or the side that faces the player if it was the middle. */
	private static Direction hitSide(BlockPos pos, BlockHitResult hit) {
		Vec3 offset = hit.getLocation().subtract(Vec3.atCenterOf(pos));
		for (Direction side : Direction.values()) {
			if (offset.dot(Vec3.atLowerCornerOf(side.getUnitVec3i())) > 0.32) {
				return side;
			}
		}

		return hit.getDirection();
	}

	/** Sneaking with empty hands takes off the cover, and then the anchors. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.isShiftKeyDown() || !state.getValue(FITTED)) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CableBlockEntity cable) {
			player.getInventory().placeItemBackInInventory(cable.takeOne(), Prediction.SERVER_ONLY);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(FITTED) ? new CableBlockEntity(pos, state) : null;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.getValue(FITTED) && level.getBlockEntity(pos) instanceof CableBlockEntity cable && cable.cover() != null) {
			return Shapes.block();
		}

		int key = 0;
		for (Direction side : Direction.values()) {
			if (state.getValue(SIDES.get(side))) {
				key |= 1 << side.ordinal();
				if (this.kind == Kind.DENSE && this.isThickerThan(level.getBlockState(pos.relative(side)))) {
					key |= 1 << side.ordinal() + 6;
				}
			}
		}

		return this.shapes.computeIfAbsent(key, this::shapeOf);
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
