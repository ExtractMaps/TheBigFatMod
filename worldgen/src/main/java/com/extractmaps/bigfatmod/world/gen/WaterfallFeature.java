package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

/** Looks for the edge of a cliff near the origin and lets a short stream run over it into a pool. */
public record WaterfallFeature(int minDrop, int tries) implements Feature {
	public static final MapCodec<WaterfallFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.intRange(3, 64).fieldOf("min_drop").forGetter(WaterfallFeature::minDrop),
		Codec.intRange(1, 64).fieldOf("tries").forGetter(WaterfallFeature::tries)
	).apply(i, WaterfallFeature::new));
	private static final int STREAM = 4;
	private static final int CUT = 3;

	@Override
	public MapCodec<WaterfallFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		for (int i = 0; i < tries; i++) {
			int x = origin.getX() + random.nextInt(13) - 6;
			int z = origin.getZ() + random.nextInt(13) - 6;
			Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(random);
			BlockPos edge = top(level, x, z);
			if (edge.getY() - top(level, x + out.getStepX() * 3, z + out.getStepZ() * 3).getY() >= minDrop && flow(level, edge, out)) {
				return true;
			}
		}

		return false;
	}

	private static boolean flow(WorldGenLevel level, BlockPos edge, Direction out) {
		Direction side = out.getClockWise();
		for (int back = 0; back < STREAM; back++) {
			for (int across = -1; across <= 2; across++) {
				BlockPos pos = edge.relative(out, -back).relative(side, across);
				// The stream needs solid ground below and beside it. It may cut into ground that rises behind the edge.
				boolean bed = across == 0 || across == 1;
				if (!solid(level, pos) || bed && (!solid(level, pos.below()) || level.getBlockState(pos.above(CUT + 1)).isSolidRender())) {
					return false;
				}
			}
		}
		if (!solid(level, edge.relative(out, -STREAM)) || !solid(level, edge.relative(out, -STREAM).relative(side)) || !level.isEmptyBlock(edge.relative(out))) {
			return false;
		}

		for (int across = 0; across <= 1; across++) {
			for (int back = 0; back < STREAM; back++) {
				BlockPos pos = edge.relative(out, -back).relative(side, across);
				for (int up = CUT; up > 0; up--) {
					level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), 2);
				}
				water(level, pos);
				level.setBlock(pos.below(), Blocks.GRAVEL.defaultBlockState(), 2);
			}
		}
		pool(level, top(level, edge.getX() + out.getStepX() * 4, edge.getZ() + out.getStepZ() * 4));
		return true;
	}

	/** Digs a round pool wherever the ground around it is high enough to hold the water. */
	private static void pool(WorldGenLevel level, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, 0, -3), middle.offset(3, 0, 3))) {
			int dx = pos.getX() - middle.getX();
			int dz = pos.getZ() - middle.getZ();
			if (dx * dx + dz * dz <= 8 && solid(level, pos.below()) && level.getBlockState(pos.above()).canBeReplaced() && Direction.Plane.HORIZONTAL.stream().allMatch(
				d -> solid(level, pos.relative(d)) || level.getFluidState(pos.relative(d)).is(Fluids.WATER)
			)) {
				level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
				water(level, pos);
			}
		}
	}

	private static void water(WorldGenLevel level, BlockPos pos) {
		level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
		level.scheduleTick(pos, Fluids.WATER, 0);
	}

	private static BlockPos top(WorldGenLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
	}

	private static boolean solid(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isSolidRender() && state.getFluidState().isEmpty();
	}
}
