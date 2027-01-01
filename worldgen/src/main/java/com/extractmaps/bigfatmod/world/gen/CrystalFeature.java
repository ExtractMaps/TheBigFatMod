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
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A leaning crystal with a pointed end, and sometimes a smaller one that leans the other way. */
public record CrystalFeature(IntProvider length, IntProvider radius, BlockStateProvider crystal) implements Feature {
	public static final MapCodec<CrystalFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(2, 32).fieldOf("length").forGetter(CrystalFeature::length),
		IntProviders.codec(1, 4).fieldOf("radius").forGetter(CrystalFeature::radius),
		BlockStateProvider.DIRECT_CODEC.fieldOf("crystal").forGetter(CrystalFeature::crystal)
	).apply(i, CrystalFeature::new));

	@Override
	public MapCodec<CrystalFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!level.getBlockState(origin.below()).isSolidRender()) {
			return false;
		}

		float turn = random.nextFloat() * Mth.TWO_PI;
		int long1 = length.sample(random);
		float wide = radius.sample(random) + 0.3F;
		grow(level, random, origin, long1, wide, turn, 0.15F + random.nextFloat() * 0.5F);
		for (int i = random.nextInt(3); i > 0; i--) {
			turn += 1.6F + random.nextFloat() * 1.5F;
			grow(level, random, origin, Math.max(2, Math.round(long1 * (0.3F + random.nextFloat() * 0.3F))), Math.max(0.8F, wide * 0.6F), turn, 0.5F + random.nextFloat() * 0.4F);
		}
		return true;
	}

	private void grow(WorldGenLevel level, RandomSource random, BlockPos origin, int length, float wide, float turn, float lean) {
		float up = Mth.cos(lean);
		float outX = Mth.sin(lean) * Mth.cos(turn);
		float outZ = Mth.sin(lean) * Mth.sin(turn);
		// A few blocks of root, so that the foot never hangs over a slope. Long crystals stay within reach of this chunk.
		int reach = Math.min(15, Mth.ceil(length * Mth.sin(lean) + wide) + 1);
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-reach, -4, -reach), origin.offset(reach, Mth.ceil(length * up) + 2, reach))) {
			float x = pos.getX() - origin.getX();
			float y = pos.getY() - origin.getY();
			float z = pos.getZ() - origin.getZ();
			float along = x * outX + y * up + z * outZ;
			if (along < -4.0F || along > length) {
				continue;
			}
			float acrossX = Math.abs(x - along * outX);
			float acrossY = Math.abs(y - along * up);
			float acrossZ = Math.abs(z - along * outZ);
			// Six flat sides instead of a round trunk.
			float across = Math.max(Math.max(acrossX, acrossZ), (acrossX + acrossZ) * 0.72F) + acrossY * 0.25F;
			float left = (length - along) / (length * 0.35F);
			if (across <= wide * Math.min(1.0F, left) + 0.15F) {
				BlockState state = level.getBlockState(pos);
				if (state.isAir() || state.canBeReplaced() || y < 0) {
					level.setBlock(pos, crystal.getState(level, random, pos), 2);
				}
			}
		}
	}
}
