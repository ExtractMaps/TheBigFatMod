package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What an open gate is filled with. */
public class GateSurfaceBlock extends HalfTransparentBlock {
	/** The direction in which the gate is wide. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	public GateSurfaceBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? Block.box(0, 0, 7, 16, 16, 9) : Block.box(7, 0, 0, 9, 16, 16);
	}

	/** One broken surface block takes the others with it, until the gate opens again. */
	static void removeAround(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos next = pos.relative(side);
			if (level.getBlockState(next).is(ModBlocks.GATE_SURFACE)) {
				level.setBlock(next, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		removeAround(level, pos);
	}

	@Override
	protected void entityInside(
		BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise
	) {
		if (!(level instanceof ServerLevel serverLevel) || entity.isPassenger() || entity.isVehicle()) {
			return;
		} else if (entity.isOnPortalCooldown()) {
			// Counts again from when they have left it.
			entity.setPortalCooldown();
			return;
		}
		GateBlockEntity gate = find(serverLevel, pos);
		if (gate != null) {
			gate.sendThrough(entity);
		}
	}

	private static GateBlockEntity find(ServerLevel level, BlockPos pos) {
		BlockPos.MutableBlockPos down = pos.mutable();
		for (int i = 0; i < GateBlockEntity.SIZE; i++) {
			if (level.getBlockEntity(down.move(Direction.DOWN)) instanceof GateBlockEntity gate) {
				return gate.heart();
			}
		}
		return null;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(6) == 0) {
			level.addParticle(
				ParticleTypes.PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
				random.nextGaussian() * 0.3, random.nextGaussian() * 0.3, random.nextGaussian() * 0.3
			);
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(ModBlocks.QUANTUM_GATE);
	}
}
