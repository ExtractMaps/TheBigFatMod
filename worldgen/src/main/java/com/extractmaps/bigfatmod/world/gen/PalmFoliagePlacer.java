package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldGenTypes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** Eight fronds that rise a little and then hang down. */
public class PalmFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<PalmFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).apply(i, PalmFoliagePlacer::new));

	public PalmFoliagePlacer(IntProvider radius, IntProvider offset) {
		super(radius, offset);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return WorldGenTypes.PALM_FOLIAGE;
	}

	@Override
	protected void createFoliage(
		WorldGenLevel level, FoliageSetter setter, RandomSource random, TreeFeature tree, int treeHeight, FoliageAttachment attachment,
		int foliageHeight, int leafRadius, int offset
	) {
		BlockPos top = attachment.pos().above(offset);
		tryPlaceLeaf(level, setter, random, tree, top);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				boolean diagonal = dx != 0 && dz != 0;
				int length = diagonal ? leafRadius - 1 : leafRadius;
				int y = 0;
				for (int i = 1; i <= length; i++) {
					tryPlaceLeaf(level, setter, random, tree, top.offset(dx * i, y, dz * i));
					if (i >= 2 || diagonal) {
						y--;
						if (i == length) {
							tryPlaceLeaf(level, setter, random, tree, top.offset(dx * i, y, dz * i));
						}
					}
				}
			}
		}
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return 2;
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
		return false;
	}
}
