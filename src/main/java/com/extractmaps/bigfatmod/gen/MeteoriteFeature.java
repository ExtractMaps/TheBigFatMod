package com.extractmaps.bigfatmod.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A meteorite in the hole it has made, with a raised rim around it and a seed block in the middle. */
public record MeteoriteFeature(IntProvider radius, int roughness, BlockStateProvider floor, BlockStateProvider rock, BlockStateProvider heart, BlockStateProvider core) implements Feature {
	public static final MapCodec<MeteoriteFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(3, 14).fieldOf("radius").forGetter(MeteoriteFeature::radius),
		Codec.intRange(0, 32).fieldOf("roughness").forGetter(MeteoriteFeature::roughness),
		BlockStateProvider.DIRECT_CODEC.fieldOf("floor").forGetter(MeteoriteFeature::floor),
		BlockStateProvider.DIRECT_CODEC.fieldOf("rock").forGetter(MeteoriteFeature::rock),
		BlockStateProvider.DIRECT_CODEC.fieldOf("heart").forGetter(MeteoriteFeature::heart),
		BlockStateProvider.DIRECT_CODEC.fieldOf("core").forGetter(MeteoriteFeature::core)
	).apply(i, MeteoriteFeature::new));

	private static final int TRIES = 8;

	@Override
	public MapCodec<MeteoriteFeature> codec() {
		return CODEC;
	}

	/** Looks for flat and dry ground in the chunk when the given place has none. */
	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int size = this.radius.sample(random);
		BlockPos spot = origin;
		for (int i = 0; i < TRIES; i++) {
			if (this.crash(level, random, spot, size)) {
				return true;
			}

			spot = new ChunkPos(SectionPos.blockToSectionCoord(origin.getX()), SectionPos.blockToSectionCoord(origin.getZ())).getBlockAt(random.nextInt(16), 0, random.nextInt(16));
		}

		return false;
	}

	private boolean crash(WorldGenLevel level, RandomSource random, BlockPos origin, int size) {
		int middle = top(level, origin.getX(), origin.getZ());
		int low = middle;
		int high = middle;
		for (int side = 0; side < 8; side++) {
			float angle = side * Mth.TWO_PI / 8.0F;
			int x = origin.getX() + Math.round(Mth.cos(angle) * size);
			int z = origin.getZ() + Math.round(Mth.sin(angle) * size);
			int top = top(level, x, z);
			low = Math.min(low, top);
			high = Math.max(high, top);
			if (!level.getFluidState(new BlockPos(x, top + 1, z)).isEmpty() || !level.getBlockState(new BlockPos(x, top, z)).isSolidRender()) {
				return false;
			}
		}
		if (high - low > this.roughness || !level.getFluidState(new BlockPos(origin.getX(), middle + 1, origin.getZ())).isEmpty()) {
			return false;
		}

		float turn = random.nextFloat() * Mth.TWO_PI;
		int deep = Math.max(2, Math.round(size * 0.45F));
		for (int dx = -size - 2; dx <= size + 2; dx++) {
			for (int dz = -size - 2; dz <= size + 2; dz++) {
				float angle = (float)Math.atan2(dz, dx);
				float away = Mth.sqrt(dx * dx + dz * dz) / (size * (1.0F + 0.08F * Mth.sin(angle * 3.0F + turn)));
				if (away > 1.12F) {
					continue;
				}
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int ground = top(level, x, z);
				int bottom = away < 0.9F ? ground - Math.round(deep * (1.0F - away * away / 0.81F)) : ground + (away < 1.07F ? 2 : 1);
				for (int y = Math.max(ground, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)) + 1; y > bottom; y--) {
					BlockPos pos = new BlockPos(x, y, z);
					if (!level.isEmptyBlock(pos)) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
					}
				}
				for (int y = Math.min(ground, bottom) - 1; y <= bottom; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					level.setBlock(pos, this.floor.getState(level, random, pos), 2);
				}
			}
		}

		float ball = Math.max(2.0F, size * 0.36F);
		BlockPos centre = new BlockPos(origin.getX(), top(level, origin.getX(), origin.getZ()) + Math.round(ball * 0.5F), origin.getZ());
		int reach = Mth.ceil(ball);
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))) {
			float away = Mth.sqrt((float)pos.distSqr(centre)) + random.nextFloat() * 0.7F - 0.35F;
			if (away <= ball) {
				BlockState state = (away < ball * 0.6F ? this.heart : this.rock).getState(level, random, pos);
				level.setBlock(pos, state, 2);
			}
		}

		level.setBlock(centre, this.core.getState(level, random, centre), 2);
		return true;
	}

	/** The ground, below any trees. */
	private static int top(WorldGenLevel level, int x, int z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
		while (pos.getY() > level.getMinY() && (level.getBlockState(pos).is(BlockTags.LEAVES) || level.getBlockState(pos).is(BlockTags.LOGS) || level.isEmptyBlock(pos))) {
			pos.move(Direction.DOWN);
		}

		return pos.getY();
	}
}
