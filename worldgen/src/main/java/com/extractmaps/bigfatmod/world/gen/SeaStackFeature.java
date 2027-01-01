package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A tower of rock that stands in the sea near the origin. The waves have eaten into its foot. */
public record SeaStackFeature(IntProvider height, IntProvider radius, BlockStateProvider rock, BlockStateProvider top) implements Feature {
	public static final MapCodec<SeaStackFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(3, 60).fieldOf("height").forGetter(SeaStackFeature::height),
		IntProviders.codec(1, 6).fieldOf("radius").forGetter(SeaStackFeature::radius),
		BlockStateProvider.DIRECT_CODEC.fieldOf("rock").forGetter(SeaStackFeature::rock),
		BlockStateProvider.DIRECT_CODEC.fieldOf("top").forGetter(SeaStackFeature::top)
	).apply(i, SeaStackFeature::new));

	@Override
	public MapCodec<SeaStackFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		for (int i = 0; i < 8; i++) {
			int x = origin.getX() + random.nextInt(25) - 12;
			int z = origin.getZ() + random.nextInt(25) - 12;
			int depth = level.getSeaLevel() - level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
			if (depth >= 2 && depth <= 20) {
				build(level, random, new BlockPos(x, level.getSeaLevel(), z), depth);
				return true;
			}
		}

		return false;
	}

	private void build(WorldGenLevel level, RandomSource random, BlockPos sea, int depth) {
		int tall = height.sample(random);
		float wide = radius.sample(random) + random.nextFloat();
		float turn = random.nextFloat() * Mth.TWO_PI;
		float leanX = (random.nextFloat() - 0.5F) * 3.0F;
		float leanZ = (random.nextFloat() - 0.5F) * 3.0F;
		int reach = Mth.ceil(wide + 3.0F);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float angle = (float)Math.atan2(dz, dx);
				// Ledges differ per side, so the top is uneven.
				int end = tall - Math.abs(Math.round(2.5F * Mth.sin(angle * 2.0F + turn))) - random.nextInt(2);
				for (int y = -depth - 2; y <= end; y++) {
					if (inside(dx, dz, y, tall, wide, angle, turn, leanX, leanZ)) {
						BlockPos pos = sea.offset(dx, y, dz);
						boolean last = y == end || !inside(dx, dz, y + 1, tall, wide, angle, turn, leanX, leanZ);
						level.setBlock(pos, (last && y > tall / 2 ? top : rock).getState(level, random, pos), 2);
					}
				}
			}
		}
	}

	private static boolean inside(int dx, int dz, int y, int tall, float wide, float angle, float turn, float leanX, float leanZ) {
		float up = Math.max(0, y) / (float)tall;
		float size = wide * (1.0F - 0.35F * up) + 0.7F * Mth.sin(angle * 3.0F + turn + y * 0.25F);
		if (y < 0) {
			size += 1.0F - y * 0.15F;
		} else if (y < 3) {
			size -= 0.9F;
		}
		float x = dx - leanX * up;
		float z = dz - leanZ * up;
		return x * x + z * z <= Math.max(0.6F, size * size);
	}
}
