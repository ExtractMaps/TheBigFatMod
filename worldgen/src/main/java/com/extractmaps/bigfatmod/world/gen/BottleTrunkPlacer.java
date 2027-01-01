package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldGenTypes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

/** A swollen trunk with a narrow neck and a few short branches. */
public class BottleTrunkPlacer extends TrunkPlacer {
	public static final MapCodec<BottleTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i).apply(i, BottleTrunkPlacer::new));

	public BottleTrunkPlacer(int baseHeight, int heightRandA, int heightRandB) {
		super(baseHeight, heightRandA, heightRandB);
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return WorldGenTypes.BOTTLE_TRUNK;
	}

	@Override
	public List<FoliagePlacer.FoliageAttachment> placeTrunk(
		WorldGenLevel level, BiConsumer<BlockPos, BlockState> setter, RandomSource random, int treeHeight, BlockPos origin, TreeFeature tree
	) {
		int belly = treeHeight * 3 / 5;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				boolean corner = dx != 0 && dz != 0;
				boolean middle = dx == 0 && dz == 0;
				placeBelowTrunkBlock(level, setter, random, origin.offset(dx, -1, dz), tree);
				int end = middle ? treeHeight : corner ? belly - 1 : belly + 1;
				// Starts below the ground, so nothing floats on a slope.
				for (int y = middle ? 0 : -2; y < end; y++) {
					placeLog(level, setter, random, origin.offset(dx, y, dz), tree);
				}
			}
		}

		List<FoliagePlacer.FoliageAttachment> crowns = new ArrayList<>();
		crowns.add(new FoliagePlacer.FoliageAttachment(origin.above(treeHeight), 0, false));
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (random.nextInt(4) == 0) {
				continue;
			}
			BlockPos at = origin.above(treeHeight - 2 - random.nextInt(2));
			int length = 2 + random.nextInt(2);
			for (int i = 1; i <= length; i++) {
				at = at.relative(side);
				if (i == length) {
					at = at.above();
				}
				placeLog(level, setter, random, at, tree, state -> state.trySetValue(RotatedPillarBlock.AXIS, side.getAxis()));
			}
			crowns.add(new FoliagePlacer.FoliageAttachment(at.above(), 0, false));
		}
		return crowns;
	}
}
