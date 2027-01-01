package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A thick root that winds from the roof of a cave down into its floor and spreads there. */
public record RootPillarFeature(BlockState root, int maxHeight) implements Feature {
	public static final MapCodec<RootPillarFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BlockState.FULL_CODEC.fieldOf("root").forGetter(RootPillarFeature::root),
		Codec.intRange(2, 32).fieldOf("max_height").forGetter(RootPillarFeature::maxHeight)
	).apply(i, RootPillarFeature::new));

	@Override
	public MapCodec<RootPillarFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!level.isEmptyBlock(origin) || !level.getBlockState(origin.above()).isSolidRender()) {
			return false;
		}
		int length = 1;
		while (level.isEmptyBlock(origin.below(length))) {
			if (++length > maxHeight) {
				return false;
			}
		}
		if (!level.getFluidState(origin.below(length)).isEmpty()) {
			return false;
		}

		BlockPos pos = origin.above();
		level.setBlock(pos, root, 2);
		for (int i = 0; i <= length + 2; i++) {
			if (i > 0 && random.nextInt(4) == 0) {
				Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
				if (level.isEmptyBlock(pos.relative(side))) {
					pos = pos.relative(side);
					level.setBlock(pos, root.trySetValue(RotatedPillarBlock.AXIS, side.getAxis()), 2);
				}
			}
			BlockPos next = pos.below();
			boolean floor = !level.isEmptyBlock(next);
			if (floor || i == 1) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					if (random.nextInt(3) > 0 && level.isEmptyBlock(pos.relative(side))) {
						level.setBlock(pos.relative(side), root.trySetValue(RotatedPillarBlock.AXIS, side.getAxis()), 2);
					}
				}
			}
			if (floor && i > 0) {
				return true;
			}
			pos = next;
			level.setBlock(pos, root, 2);
		}
		return true;
	}
}
