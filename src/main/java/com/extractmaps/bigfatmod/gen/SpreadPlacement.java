package com.extractmaps.bigfatmod.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/** Picks one chunk in every square of so many chunks. Which one only depends on the seed of the world, so it can be worked out without loading the chunk. */
public record SpreadPlacement(int spacing, int salt) implements PlacementFilter {
	public static final MapCodec<SpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(Codec.intRange(1, 256).fieldOf("spacing").forGetter(SpreadPlacement::spacing), Codec.INT.fieldOf("salt").forGetter(SpreadPlacement::salt))
			.apply(i, SpreadPlacement::new)
	);
	private static final long X_FACTOR = 341873128712L;
	private static final long Z_FACTOR = 132897987541L;

	/** The chosen chunk of the square that this chunk is in. */
	public ChunkPos chosenChunk(long seed, int chunkX, int chunkZ) {
		int squareX = Math.floorDiv(chunkX, this.spacing);
		int squareZ = Math.floorDiv(chunkZ, this.spacing);
		RandomSource random = RandomSource.create(seed + this.salt + squareX * X_FACTOR + squareZ * Z_FACTOR);
		return new ChunkPos(squareX * this.spacing + random.nextInt(this.spacing), squareZ * this.spacing + random.nextInt(this.spacing));
	}

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		int x = SectionPos.blockToSectionCoord(origin.getX());
		int z = SectionPos.blockToSectionCoord(origin.getZ());
		return this.chosenChunk(context.level().getSeed(), x, z).equals(new ChunkPos(x, z));
	}

	@Override
	public MapCodec<SpreadPlacement> codec() {
		return CODEC;
	}
}
