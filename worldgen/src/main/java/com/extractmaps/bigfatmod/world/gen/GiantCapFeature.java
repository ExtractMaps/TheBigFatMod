package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A mushroom as tall as a tree: a leaning stem and a hollow cap with a hanging rim. */
public record GiantCapFeature(IntProvider height, IntProvider radius, BlockState stem, BlockState cap) implements Feature {
	public static final MapCodec<GiantCapFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(3, 24).fieldOf("height").forGetter(GiantCapFeature::height),
		IntProviders.codec(1, 6).fieldOf("radius").forGetter(GiantCapFeature::radius),
		BlockState.FULL_CODEC.fieldOf("stem").forGetter(GiantCapFeature::stem),
		BlockState.FULL_CODEC.fieldOf("cap").forGetter(GiantCapFeature::cap)
	).apply(i, GiantCapFeature::new));

	@Override
	public MapCodec<GiantCapFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int tall = height.sample(random);
		int wide = radius.sample(random);
		if (!level.getBlockState(origin.below()).isSolidRender()) {
			return false;
		}

		// The cap leans away from the foot by at most two blocks.
		float turn = random.nextFloat() * Mth.TWO_PI;
		float lean = tall > 6 ? random.nextFloat() * 2.0F : 0.0F;
		BlockPos top = along(origin, tall, tall, turn, lean);
		for (BlockPos pos : BlockPos.betweenClosed(top.offset(-wide, -2, -wide), top.offset(wide, 2, wide))) {
			if (!free(level, pos)) {
				return false;
			}
		}
		for (int y = 1; y < tall; y++) {
			if (!free(level, along(origin, y, tall, turn, lean))) {
				return false;
			}
		}

		for (int y = -1; y < tall; y++) {
			BlockPos pos = along(origin, y, tall, turn, lean);
			level.setBlock(pos, stem, 2);
			// Where the stem steps sideways, both blocks stay, so it never hangs by a corner.
			level.setBlock(along(origin, y + 1, tall, turn, lean).below(), stem, 2);
		}
		int high = Math.max(2, Math.round(wide * 0.7F));
		for (int dx = -wide; dx <= wide; dx++) {
			for (int dz = -wide; dz <= wide; dz++) {
				float away = Mth.sqrt(dx * dx + dz * dz) / (wide + 0.35F);
				if (away > 1.0F) {
					continue;
				}
				int roof = Math.round(high * Mth.sqrt(1.0F - away * away));
				boolean rim = away > 1.0F - 1.0F / (wide + 0.35F);
				for (int y = rim ? -1 - random.nextInt(2) : Math.max(0, roof - 1); y <= roof; y++) {
					BlockPos pos = top.offset(dx, y, dz);
					if (free(level, pos)) {
						level.setBlock(pos, cap, 2);
					}
				}
			}
		}
		return true;
	}

	private static BlockPos along(BlockPos origin, int y, int tall, float turn, float lean) {
		float up = (float)y / tall;
		float out = Math.max(0.0F, up) * up * lean;
		return origin.offset(Math.round(Mth.cos(turn) * out), y, Math.round(Mth.sin(turn) * out));
	}

	private static boolean free(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
	}
}
