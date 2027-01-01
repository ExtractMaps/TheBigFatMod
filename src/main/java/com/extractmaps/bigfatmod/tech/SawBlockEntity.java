package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SawBlockEntity extends ProcessingBlockEntity {
	/** Ticks to cut through a trunk at the speed of a hand crank. */
	private static final int FELLING_TIME = 60;
	private static final int MAX_LOGS = 256;

	private float cut;

	public SawBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side == this.getBlockState().getValue(SawBlock.FACING).getOpposite();
	}

	@Override
	protected void serverTick(ServerLevel level) {
		super.serverTick(level);
		BlockPos front = this.worldPosition.relative(this.getBlockState().getValue(SawBlock.FACING));
		if (this.speed() == 0.0F || !level.isLoaded(front) || !level.getBlockState(front).is(BlockTags.LOGS)) {
			this.stopCutting(level, front);
			return;
		}

		this.cut += Math.abs(this.speed()) / HandCrankBlockEntity.SPEED;
		level.destroyBlockProgress(this.worldPosition.hashCode(), front, (int)(this.cut * 10 / FELLING_TIME));
		if (this.cut >= FELLING_TIME) {
			this.stopCutting(level, front);
			for (BlockPos log : treeAt(level, front)) {
				level.destroyBlock(log, true);
			}
		}
	}

	private void stopCutting(ServerLevel level, BlockPos front) {
		if (this.cut > 0.0F) {
			this.cut = 0.0F;
			level.destroyBlockProgress(this.worldPosition.hashCode(), front, -1);
		}
	}

	/** All logs from the trunk upwards. Without leaves that grew by themselves it is somebody's building, and only the one log is cut. */
	private static List<BlockPos> treeAt(ServerLevel level, BlockPos trunk) {
		List<BlockPos> logs = new ArrayList<>(List.of(trunk));
		Set<BlockPos> seen = new HashSet<>(logs);
		boolean leaves = false;
		for (int i = 0; i < logs.size() && logs.size() < MAX_LOGS; i++) {
			for (BlockPos near : BlockPos.betweenClosed(logs.get(i).offset(-1, 0, -1), logs.get(i).offset(1, 1, 1))) {
				if (!level.isLoaded(near)) {
					continue;
				}

				BlockState state = level.getBlockState(near);
				if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) {
					leaves = true;
				} else if (state.is(BlockTags.LOGS) && seen.add(near.immutable())) {
					logs.add(near.immutable());
				}
			}
		}

		return leaves ? logs : List.of(trunk);
	}
}
