package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.Fluids;

/** Digs a small pool of water that never spills, with its own floor and rim and now and then something growing in it. */
public record PoolFeature(
	IntProvider radius, int depth, int roughness, BlockStateProvider floor, Optional<BlockStateProvider> rim, Optional<BlockStateProvider> content, float chance, BlockState fluid
) implements Feature {
	public static final MapCodec<PoolFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(1, 9).fieldOf("radius").forGetter(PoolFeature::radius),
		Codec.intRange(1, 8).fieldOf("depth").forGetter(PoolFeature::depth),
		Codec.intRange(0, 8).fieldOf("roughness").forGetter(PoolFeature::roughness),
		BlockStateProvider.DIRECT_CODEC.fieldOf("floor").forGetter(PoolFeature::floor),
		BlockStateProvider.DIRECT_CODEC.optionalFieldOf("rim").forGetter(PoolFeature::rim),
		BlockStateProvider.DIRECT_CODEC.optionalFieldOf("content").forGetter(PoolFeature::content),
		Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 0.0F).forGetter(PoolFeature::chance),
		BlockState.FULL_CODEC.optionalFieldOf("fluid", Blocks.WATER.defaultBlockState()).forGetter(PoolFeature::fluid)
	).apply(i, PoolFeature::new));

	@Override
	public MapCodec<PoolFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int size = radius.sample(random);
		float turn = random.nextFloat() * Mth.TWO_PI;
		float stretch = 0.65F + random.nextFloat() * 0.35F;
		int reach = size + 2;
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (distance(dx, dz, turn, stretch) <= size + 1.6F) {
					int top = top(level, origin.getX() + dx, origin.getZ() + dz);
					low = Math.min(low, top);
					high = Math.max(high, top);
				}
			}
		}
		if (high - low > roughness) {
			return false;
		}

		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float away = distance(dx, dz, turn, stretch);
				BlockPos surface = new BlockPos(origin.getX() + dx, low, origin.getZ() + dz);
				if (away <= size + 1.6F && !firm(level, surface) || away <= size && !level.getFluidState(surface.above()).isEmpty()) {
					return false;
				}
			}
		}
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float away = distance(dx, dz, turn, stretch);
				BlockPos surface = new BlockPos(origin.getX() + dx, low, origin.getZ() + dz);
				if (away <= size) {
					int deep = Math.max(1, Math.round(depth * (1.15F - away / (size + 0.5F))));
					for (int up = high - low + 1; up > 0; up--) {
						level.setBlock(surface.above(up), Blocks.AIR.defaultBlockState(), 2);
					}
					for (int down = 0; down < deep; down++) {
						level.setBlock(surface.below(down), fluid, 2);
					}
					BlockPos bed = surface.below(deep);
					level.setBlock(bed, floor.getState(level, random, bed), 2);
					if (content.isPresent() && random.nextFloat() < chance) {
						BlockState state = content.get().getState(level, random, bed.above());
						if (state.canSurvive(level, bed.above()) && state.getFluidState().is(Fluids.WATER)) {
							level.setBlock(bed.above(), state, 2);
						}
					}
				} else if (away <= size + 1.6F && rim.isPresent()) {
					BlockPos edge = surface.atY(top(level, surface.getX(), surface.getZ()));
					if (!level.getFluidState(edge.above()).is(Fluids.WATER)) {
						level.setBlock(edge.above(), Blocks.AIR.defaultBlockState(), 2);
						level.setBlock(edge, rim.get().getState(level, random, edge), 2);
					}
				}
			}
		}
		return true;
	}

	/** Distance from the middle in a stretched and slightly wobbly circle. */
	private static float distance(int dx, int dz, float turn, float stretch) {
		float along = dx * Mth.cos(turn) + dz * Mth.sin(turn);
		float across = (dz * Mth.cos(turn) - dx * Mth.sin(turn)) / stretch;
		float angle = (float)Math.atan2(across, along);
		return Mth.sqrt(along * along + across * across) * (1.0F + 0.12F * Mth.sin(angle * 3.0F + turn));
	}

	static int top(WorldGenLevel level, int x, int z) {
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
	}

	private static boolean firm(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isSolidRender() && !state.is(net.minecraft.tags.BlockTags.LOGS) || level.getFluidState(pos).is(Fluids.WATER);
	}
}
