package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DrillBlockEntity extends RotationBlockEntity {
	public static final int POWER_USED = 24;
	/** Ticks for each point of hardness, at the speed of a hand crank. Stone has 1.5 of them. */
	private static final float TIME_PER_HARDNESS = 20.0F;
	private static final float SHORTEST_TIME = 5.0F;

	private float progress;

	public DrillBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DRILL, pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side == this.getBlockState().getValue(DrillBlock.FACING).getOpposite();
	}

	@Override
	public int powerUsed() {
		return POWER_USED;
	}

	void serverTick(ServerLevel level) {
		BlockPos front = this.worldPosition.relative(this.getBlockState().getValue(DrillBlock.FACING));
		if (this.speed() == 0.0F || !level.isLoaded(front) || !this.canBreak(level, front)) {
			this.stop(level, front);
			return;
		}

		BlockState target = level.getBlockState(front);
		float time = Math.max(SHORTEST_TIME, target.getDestroySpeed(level, front) * TIME_PER_HARDNESS);
		this.progress += Math.abs(this.speed()) / HandCrankBlockEntity.SPEED;
		level.destroyBlockProgress(this.worldPosition.hashCode(), front, (int)(this.progress * 10 / time));
		if (this.progress >= time) {
			this.stop(level, front);
			var drops = Block.getDrops(target, level, front, null, null, tool());
			level.destroyBlock(front, false);
			drops.forEach(drop -> Block.popResource(level, front, drop));
		}
	}

	/** Leaves alone what an iron pickaxe cannot mine, and everything that stores something, like chests and machines. */
	private boolean canBreak(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir()
			&& state.getFluidState().isEmpty()
			&& !state.hasBlockEntity()
			&& state.getDestroySpeed(level, pos) >= 0.0F
			&& (!state.requiresCorrectToolForDrops() || tool().isCorrectToolForDrops(state));
	}

	private static ItemStack tool() {
		return new ItemStack(Items.IRON_PICKAXE);
	}

	private void stop(ServerLevel level, BlockPos front) {
		if (this.progress > 0.0F) {
			this.progress = 0.0F;
			level.destroyBlockProgress(this.worldPosition.hashCode(), front, -1);
		}
	}
}
