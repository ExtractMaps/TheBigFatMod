package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

/** A rotting wooden path over the pools of a bog, with planks missing here and there. */
public record BoardwalkFeature() implements Feature {
	public static final MapCodec<BoardwalkFeature> CODEC = MapCodec.unit(new BoardwalkFeature());
	private static final int HALF_LENGTH = 13;

	@Override
	public MapCodec<BoardwalkFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		boolean alongX = random.nextBoolean();
		Direction across = alongX ? Direction.SOUTH : Direction.EAST;
		int y = generator.getSeaLevel();
		boolean placed = false;
		for (int step = -HALF_LENGTH; step <= HALF_LENGTH; step++) {
			for (int side = 0; side < 2; side++) {
				BlockPos pos = new BlockPos(origin.getX() + (alongX ? step : 0), y, origin.getZ() + (alongX ? 0 : step)).relative(across, side);
				int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ());
				if (surface != y || !level.getBlockState(pos).canBeReplaced() || random.nextInt(6) == 0) {
					continue;
				}

				boolean post = Math.floorMod(step, 5) == 0;
				Block block = post ? WorldBlocks.LARCH.log : WorldBlocks.LARCH.slab;
				level.setBlock(pos, post ? block.defaultBlockState() : block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM), 2);
				for (BlockPos under = pos.below(); post && level.getFluidState(under).is(Fluids.WATER); under = under.below()) {
					level.setBlock(under, block.defaultBlockState(), 2);
				}
				placed = true;
			}
		}

		return placed;
	}
}
