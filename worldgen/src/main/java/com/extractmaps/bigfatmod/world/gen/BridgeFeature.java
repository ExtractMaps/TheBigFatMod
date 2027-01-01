package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** An arched bridge from one bank of a river to the other, where the river is narrow enough and the land beside it is right. */
public record BridgeFeature(TagKey<Biome> land, int longest, BlockStateProvider stone, BlockStateProvider slab, BlockStateProvider rail) implements Feature {
	public static final MapCodec<BridgeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		TagKey.codec(Registries.BIOME).fieldOf("land").forGetter(BridgeFeature::land),
		Codec.intRange(4, 30).fieldOf("longest").forGetter(BridgeFeature::longest),
		BlockStateProvider.DIRECT_CODEC.fieldOf("stone").forGetter(BridgeFeature::stone),
		BlockStateProvider.DIRECT_CODEC.fieldOf("slab").forGetter(BridgeFeature::slab),
		BlockStateProvider.DIRECT_CODEC.fieldOf("rail").forGetter(BridgeFeature::rail)
	).apply(i, BridgeFeature::new));
	/** Further away than this a feature may touch a chunk that is not ready. */
	private static final int REACH = 16;

	@Override
	public MapCodec<BridgeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (dry(level, origin)) {
			return false;
		}

		Direction best = null;
		int shortest = longest + 1;
		for (Direction way : new Direction[] {Direction.EAST, Direction.SOUTH}) {
			int length = bank(level, origin, way) + bank(level, origin, way.getOpposite());
			if (length < shortest) {
				shortest = length;
				best = way;
			}
		}
		if (best == null || shortest < 5) {
			return false;
		}

		// Two blocks of solid bank on both sides carry the ends.
		int back = bank(level, origin, best.getOpposite()) + 1;
		int ahead = bank(level, origin, best) + 1;
		if (back > REACH - 1 || ahead > REACH - 1) {
			return false;
		}
		int from = top(level, origin.relative(best, -back));
		int to = top(level, origin.relative(best, ahead));
		if (Math.abs(from - to) > 2 || Math.min(from, to) < level.getSeaLevel() - 1 || !level.getBiome(origin.relative(best, ahead + 1).atY(from)).is(land) && !level.getBiome(origin.relative(best, -back - 1).atY(from)).is(land)) {
			return false;
		}

		Direction side = best.getClockWise();
		float rise = Math.min(3.0F, 0.8F + (back + ahead) * 0.1F);
		for (int step = -back; step <= ahead; step++) {
			float along = (step + back) / (float)(back + ahead);
			float middle = 2.0F * along - 1.0F;
			// Counted in half blocks, so that the deck goes up in slabs.
			int halves = Math.round(2.0F * (Mth.lerp(along, from, to) + rise * (1.0F - middle * middle)));
			int deck = Math.floorDiv(halves, 2);
			boolean half = Math.floorMod(halves, 2) == 1;
			int under = deck - 1 - Math.round(5.0F * middle * middle * middle * middle);
			boolean end = step == -back || step == ahead;
			for (int across = -2; across <= 2; across++) {
				BlockPos column = origin.relative(best, step).relative(side, across);
				boolean edge = Math.abs(across) == 2;
				int full = edge && half ? deck + 1 : deck;
				for (int y = full; y >= under || end && y > deck - 6; y--) {
					BlockPos pos = column.atY(y);
					if (y < deck && level.getBlockState(pos).isSolidRender()) {
						break;
					}
					set(level, pos, stone.getState(level, random, pos));
				}
				for (int y = full + 1; y <= full + 4; y++) {
					BlockPos pos = column.atY(y);
					if (!level.isEmptyBlock(pos)) {
						set(level, pos, Blocks.AIR.defaultBlockState());
					}
				}
				BlockPos above = column.atY(full + 1);
				if (edge && end) {
					set(level, above, stone.getState(level, random, above));
					set(level, above.above(), Blocks.LANTERN.defaultBlockState());
				} else if (edge && random.nextInt(14) > 0) {
					set(level, above, rail.getState(level, random, above));
				} else if (!edge && half) {
					set(level, above, slab.getState(level, random, above));
				}
			}
		}
		return true;
	}

	/** Walls join their neighbours once the chunk is ready. */
	private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		if (!state.isSolidRender() && !state.isAir()) {
			level.getChunk(pos).markPosForPostProcessing(pos);
		}
	}

	/** The number of blocks to the first two blocks of dry land. */
	private int bank(WorldGenLevel level, BlockPos origin, Direction way) {
		for (int step = 1; step < REACH; step++) {
			if (dry(level, origin.relative(way, step)) && dry(level, origin.relative(way, step + 1))) {
				return step;
			}
		}
		return 100;
	}

	private static boolean dry(WorldGenLevel level, BlockPos column) {
		int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ());
		return level.getFluidState(column.atY(y)).isEmpty() && y >= level.getSeaLevel();
	}

	private static int top(WorldGenLevel level, BlockPos column) {
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) - 1;
	}
}
