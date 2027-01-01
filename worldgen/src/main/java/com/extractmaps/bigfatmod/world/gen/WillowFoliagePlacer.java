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

/** A round, wide crown whose rim hangs down. */
public class WillowFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<WillowFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).apply(i, WillowFoliagePlacer::new));

	public WillowFoliagePlacer(IntProvider radius, IntProvider offset) {
		super(radius, offset);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return WorldGenTypes.WILLOW_FOLIAGE;
	}

	@Override
	protected void createFoliage(
		WorldGenLevel level, FoliageSetter setter, RandomSource random, TreeFeature tree, int treeHeight, FoliageAttachment attachment,
		int foliageHeight, int leafRadius, int offset
	) {
		BlockPos center = attachment.pos().above(offset);
		int radius = leafRadius + attachment.radiusOffsetXZ();
		disc(level, setter, random, tree, center.above(1), radius - 1.6F, 0.0F);
		disc(level, setter, random, tree, center, radius - 0.6F, 0.0F);
		disc(level, setter, random, tree, center.below(), radius + 0.3F, 0.0F);
		// Only the rim goes on below the crown, which leaves room to stand under the tree.
		disc(level, setter, random, tree, center.below(2), radius + 0.3F, radius - 1.0F);
	}

	private static void disc(
		WorldGenLevel level, FoliageSetter setter, RandomSource random, TreeFeature tree, BlockPos center, float outer, float inner
	) {
		int reach = (int)Math.ceil(outer);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				float distance = (float)Math.sqrt(x * x + z * z);
				boolean rim = distance > outer - 0.8F;
				if (distance <= outer && distance >= inner && !(rim && random.nextInt(inner > 0.0F ? 3 : 7) == 0)) {
					tryPlaceLeaf(level, setter, random, tree, center.offset(x, 0, z));
				}
			}
		}
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return 4;
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
		return false;
	}
}
