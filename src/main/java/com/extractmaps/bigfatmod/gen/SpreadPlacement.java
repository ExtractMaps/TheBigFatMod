package com.extractmaps.bigfatmod.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import org.jspecify.annotations.Nullable;

/**
 * Picks at most one chunk in every square of so many chunks, and never two that are closer than the separation.
 *
 * <p>It only depends on the seed of the world and the shape of its land, so it can be worked out without loading the chunk.
 */
public record SpreadPlacement(int spacing, int separation, int salt) implements PlacementFilter {
	public static final MapCodec<SpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
			Codec.intRange(1, 1024).fieldOf("spacing").forGetter(SpreadPlacement::spacing),
			Codec.intRange(0, 1023).fieldOf("separation").forGetter(SpreadPlacement::separation),
			Codec.INT.fieldOf("salt").forGetter(SpreadPlacement::salt)
		).apply(i, SpreadPlacement::new)
	);
	private static final long X_FACTOR = 341873128712L;
	private static final long Z_FACTOR = 132897987541L;
	/** How many chunks of a square are tried until one has dry and flat land. */
	private static final int TRIES = 12;
	private static final int REACH = 8;
	private static final int MAX_SLOPE = 5;

	/** How many chunks wide the part of a square is where something can be. */
	public int range() {
		return Math.max(1, this.spacing - this.separation);
	}

	private RandomSource random(long seed, int squareX, int squareZ) {
		return RandomSource.create(seed + this.salt + squareX * X_FACTOR + squareZ * Z_FACTOR);
	}

	private ChunkPos next(RandomSource random, int squareX, int squareZ) {
		return new ChunkPos(squareX * this.spacing + random.nextInt(this.range()), squareZ * this.spacing + random.nextInt(this.range()));
	}

	/** The chosen chunk of a square, or null if it has no good land. */
	public @Nullable ChunkPos chosenChunk(ServerLevel level, int squareX, int squareZ) {
		RandomSource random = this.random(level.getSeed(), squareX, squareZ);
		for (int i = 0; i < TRIES; i++) {
			ChunkPos chunk = this.next(random, squareX, squareZ);
			if (isGoodLand(level, chunk)) {
				return chunk;
			}
		}
		return null;
	}

	/** Dry and flat, as far as the generator knows before there are any blocks. */
	private static boolean isGoodLand(ServerLevel level, ChunkPos chunk) {
		BlockPos middle = chunk.getMiddleBlockPosition(0);
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		for (int i = 0; i < 5; i++) {
			int x = middle.getX() + (i == 1 ? REACH : i == 2 ? -REACH : 0);
			int z = middle.getZ() + (i == 3 ? REACH : i == 4 ? -REACH : 0);
			int ground = height(level, x, z, Heightmap.Types.OCEAN_FLOOR_WG);
			low = Math.min(low, ground);
			high = Math.max(high, ground);
			if (high - low > MAX_SLOPE || height(level, x, z, Heightmap.Types.WORLD_SURFACE_WG) != ground) {
				return false;
			}
		}
		return true;
	}

	private static int height(ServerLevel level, int x, int z, Heightmap.Types type) {
		var source = level.getChunkSource();
		return source.getGenerator().getFirstFreeHeight(x, z, type, level, source.randomState());
	}

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		ChunkPos here = ChunkPos.containing(origin);
		int squareX = Math.floorDiv(here.x(), this.spacing);
		int squareZ = Math.floorDiv(here.z(), this.spacing);
		// Looking at the land takes time, and nearly all chunks are out of the question before that.
		RandomSource candidates = this.random(context.level().getSeed(), squareX, squareZ);
		for (int i = 0; i < TRIES; i++) {
			if (this.next(candidates, squareX, squareZ).equals(here)) {
				return here.equals(this.chosenChunk(context.level().getLevel(), squareX, squareZ));
			}
		}
		return false;
	}

	@Override
	public MapCodec<SpreadPlacement> codec() {
		return CODEC;
	}
}
