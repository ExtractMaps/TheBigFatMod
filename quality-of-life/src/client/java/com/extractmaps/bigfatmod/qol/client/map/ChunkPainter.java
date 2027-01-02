package com.extractmaps.bigfatmod.qol.client.map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/** Draws a chunk as seen from above in the colours that the maps of the game use, with light and dark slopes. */
final class ChunkPainter {
	private final int[] heights = new int[16];
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	@Nullable
	static LevelChunk chunk(ClientLevel level, int x, int z) {
		return level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
	}

	void paint(ClientLevel level, LevelChunk chunk, int[] colors) {
		int left = chunk.getPos().getMinBlockX();
		int top = chunk.getPos().getMinBlockZ();
		// The slope of the first row depends on the chunk to the north.
		LevelChunk north = chunk(level, chunk.getPos().x(), chunk.getPos().z() - 1);
		for (int x = 0; x < 16; x++) {
			if (north != null) {
				this.findTop(level, north, left + x, top - 1);
				this.heights[x] = this.pos.getY();
			} else {
				this.heights[x] = Integer.MIN_VALUE;
			}
		}
		for (int z = 0; z < 16; z++) {
			for (int x = 0; x < 16; x++) {
				BlockState state = this.findTop(level, chunk, left + x, top + z);
				int y = this.pos.getY();
				MapColor color = state.getMapColor(level, this.pos);
				boolean odd = (x + z & 1) == 1;
				MapColor.Brightness brightness;
				if (!state.getFluidState().isEmpty()) {
					int depth = 0;
					while (depth < 10 && !chunk.getBlockState(this.pos).getFluidState().isEmpty()) {
						this.pos.move(0, -1, 0);
						depth++;
					}
					double dark = depth * 0.1 + (odd ? 0.2 : 0);
					brightness = dark < 0.5 ? MapColor.Brightness.HIGH : dark > 0.9 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
				} else {
					int before = this.heights[x] == Integer.MIN_VALUE ? y : this.heights[x];
					double slope = (y - before) * 0.8 + (odd ? 0.2 : -0.2);
					brightness = slope > 0.6 ? MapColor.Brightness.HIGH : slope < -0.6 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
				}
				this.heights[x] = y;
				colors[z * 16 + x] = color == MapColor.NONE ? 0xFF101113 : color.calculateARGBColor(brightness);
			}
		}
	}

	/** Goes down through grass, flowers and glass to what a map shows. */
	private BlockState findTop(ClientLevel level, LevelChunk chunk, int x, int z) {
		this.pos.set(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15), z);
		BlockState state = chunk.getBlockState(this.pos);
		while (this.pos.getY() > level.getMinY() && !isShown(level, this.pos, state)) {
			this.pos.move(0, -1, 0);
			state = chunk.getBlockState(this.pos);
		}
		return state;
	}

	private static boolean isShown(ClientLevel level, BlockPos pos, BlockState state) {
		if (state.isAir() || state.getMapColor(level, pos) == MapColor.NONE) {
			return false;
		}
		return !state.getFluidState().isEmpty() || state.is(Blocks.SNOW) || !state.getCollisionShape(level, pos).isEmpty();
	}
}
