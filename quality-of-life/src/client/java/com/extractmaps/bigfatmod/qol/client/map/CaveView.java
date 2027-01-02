package com.extractmaps.bigfatmod.qol.client.map;

import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.MapColor;

/**
 * Finds the floor of the cave or the building that the player is in. It spreads from the feet of the player like water, so it never shows a cave that is
 * closed off. The work is split over several ticks.
 */
final class CaveView {
	static final int RADIUS = 64;
	static final int SIZE = 2 * RADIUS;
	private static final int UNSEEN = Integer.MIN_VALUE;
	private static final int WALL = 0xFF34363A;
	/** How high a step can be, and how deep a drop. */
	private static final int UP = 6;
	private static final int DOWN = 100;

	private final int[] floors = new int[SIZE * SIZE];
	private final int[] colors = new int[SIZE * SIZE];
	private final int[] queue = new int[SIZE * SIZE];
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private BlockPos start = BlockPos.ZERO;
	private int next;
	private int end;

	void start(ClientLevel level, BlockPos feet) {
		Arrays.fill(this.floors, UNSEEN);
		Arrays.fill(this.colors, 0);
		this.start = feet.immutable();
		this.next = 0;
		this.end = 0;
		this.enter(level, RADIUS, RADIUS, feet.getY());
	}

	BlockPos start() {
		return this.start;
	}

	/** Returns true when it is done. */
	boolean work(ClientLevel level, int columns) {
		for (int i = 0; i < columns && this.next < this.end; i++) {
			int column = this.queue[this.next++];
			int x = column % SIZE;
			int z = column / SIZE;
			int y = this.floors[column] + 1;
			this.spread(level, x, z, x + 1, z, y);
			this.spread(level, x, z, x - 1, z, y);
			this.spread(level, x, z, x, z + 1, y);
			this.spread(level, x, z, x, z - 1, y);
		}
		return this.next == this.end;
	}

	private void spread(ClientLevel level, int fromX, int fromZ, int x, int z, int y) {
		if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || this.floors[z * SIZE + x] != UNSEEN) {
			return;
		}
		for (int up = 0; up <= UP; up++) {
			if (up > 0 && !this.isOpen(level, fromX, y + up, fromZ)) {
				break;
			}
			if (this.isOpen(level, x, y + up, z)) {
				this.enter(level, x, z, y + up);
				return;
			}
		}
		this.colors[z * SIZE + x] = WALL;
	}

	private BlockState state(ClientLevel level, int x, int y, int z) {
		this.pos.set(this.start.getX() - RADIUS + x, y, this.start.getZ() - RADIUS + z);
		LevelChunk chunk = ChunkPainter.chunk(level, this.pos.getX() >> 4, this.pos.getZ() >> 4);
		return chunk == null ? Blocks.BEDROCK.defaultBlockState() : chunk.getBlockState(this.pos);
	}

	private boolean isOpen(ClientLevel level, int x, int y, int z) {
		BlockState state = this.state(level, x, y, z);
		return state.isAir() || state.getFluidState().isEmpty() && state.getCollisionShape(level, this.pos).isEmpty();
	}

	/** Falls down to the floor, or to the surface of water or lava. */
	private void enter(ClientLevel level, int x, int z, int y) {
		int lowest = Math.max(level.getMinY(), y - DOWN);
		while (y > lowest && this.isOpen(level, x, y - 1, z)) {
			y--;
		}
		BlockState floor = this.state(level, x, y - 1, z);
		MapColor color = floor.getMapColor(level, this.pos);
		int column = z * SIZE + x;
		this.floors[column] = y - 1;
		// What is lower is darker.
		int light = Math.clamp(225 + (y - this.start.getY()) * 7L, 110, 255);
		this.colors[column] = ARGB.scaleRGB(ARGB.opaque((color == MapColor.NONE ? MapColor.STONE : color).col), light);
		this.queue[this.end++] = column;
	}

	/** 0 for a place that was not reached. */
	int color(int x, int z) {
		return this.colors[z * SIZE + x];
	}

	boolean isFloor(int x, int z) {
		return this.floors[z * SIZE + x] != UNSEEN;
	}

	int[] colors() {
		return this.colors;
	}

	int[] floors() {
		return this.floors;
	}
}
