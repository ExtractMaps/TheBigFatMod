package com.extractmaps.bigfatmod.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Warm stone. Whoever bathes above it heals slowly. */
public class HotSpringStoneBlock extends Block {
	private static final int TICKS = 120;

	public HotSpringStoneBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** Says whether warm stone lies under this water. */
	public static boolean warms(LevelReader level, BlockPos water) {
		for (int down = 1; down <= 3; down++) {
			if (level.getBlockState(water.below(down)).getBlock() instanceof HotSpringStoneBlock) {
				return true;
			}
		}
		return false;
	}

	/** Lets a bather heal. The stone may lie up to three blocks below, so floating works as well. */
	public static void soak(LivingEntity bather) {
		if (!bather.isInWater()) {
			return;
		}

		for (int down = 0; down <= 3; down++) {
			if (bather.level().getBlockState(bather.blockPosition().below(down)).getBlock() instanceof HotSpringStoneBlock) {
				// Given again only when it has nearly run out, because a new effect starts its healing from the beginning.
				MobEffectInstance active = bather.getEffect(MobEffects.REGENERATION);
				if (active == null || active.getAmplifier() == 0 && active.endsWithin(20)) {
					bather.addEffect(new MobEffectInstance(MobEffects.REGENERATION, TICKS, 0, true, false, true));
				}
				return;
			}
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!level.getFluidState(pos.above()).is(FluidTags.WATER)) {
			return;
		}

		double x = pos.getX() + random.nextDouble();
		double z = pos.getZ() + random.nextDouble();
		level.addParticle(ParticleTypes.BUBBLE, x, pos.getY() + 1.05, z, 0.0, 0.08, 0.0);
		BlockPos surface = pos.above();
		while (level.getFluidState(surface).is(FluidTags.WATER) && surface.getY() < pos.getY() + 5) {
			surface = surface.above();
		}
		if (random.nextInt(6) == 0 && level.getBlockState(surface).isAir()) {
			level.addParticle(ParticleTypes.CLOUD, x, surface.getY(), z, 0.0, 0.03, 0.0);
		}
	}
}
