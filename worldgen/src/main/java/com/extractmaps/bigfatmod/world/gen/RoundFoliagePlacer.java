package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldGenTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** A ball of leaves with a ragged edge, a little flatter below than above. */
public class RoundFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<RoundFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(
		i -> foliagePlacerParts(i).and(Codec.floatRange(0.5F, 8.0F).fieldOf("half_height").forGetter(p -> p.halfHeight)).apply(i, RoundFoliagePlacer::new)
	);
	private final float halfHeight;

	public RoundFoliagePlacer(IntProvider radius, IntProvider offset, float halfHeight) {
		super(radius, offset);
		this.halfHeight = halfHeight;
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return WorldGenTypes.ROUND_FOLIAGE;
	}

	@Override
	protected void createFoliage(
		WorldGenLevel level, FoliageSetter setter, RandomSource random, TreeFeature tree, int treeHeight, FoliageAttachment attachment,
		int foliageHeight, int leafRadius, int offset
	) {
		BlockPos center = attachment.pos().above(offset - 1);
		float wide = leafRadius + attachment.radiusOffsetXZ() + 0.4F;
		int reach = (int)Math.ceil(wide);
		int high = (int)Math.ceil(halfHeight);
		for (int y = -high; y <= high; y++) {
			for (int x = -reach; x <= reach; x++) {
				for (int z = -reach; z <= reach; z++) {
					// The underside is flatter than the top.
					float part = y / (y < 0 ? halfHeight * 0.85F : halfHeight);
					float distance = (x * x + z * z) / (wide * wide) + part * part;
					if (distance < 0.8F || distance < 1.05F && random.nextInt(3) > 0) {
						tryPlaceLeaf(level, setter, random, tree, center.offset(x, y, z));
					}
				}
			}
		}
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return (int)Math.ceil(halfHeight) * 2;
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
		return false;
	}
}
