package com.extractmaps.bigfatmod.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** A crack that lets out hot steam. Standing on it without sneaking burns. */
public class SteamVentBlock extends Block {
	public SteamVentBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
		if (!entity.isSteppingCarefully() && entity instanceof LivingEntity) {
			entity.hurt(level.damageSources().hotFloor(), 1.0F);
		}

		super.stepOn(level, pos, onState, entity);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (level.getBlockState(pos.above()).isSolidRender()) {
			return;
		}

		double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
		double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
		if (level.getFluidState(pos.above()).isEmpty()) {
			level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, pos.getY() + 1.05, z, 0.0, 0.05 + random.nextDouble() * 0.05, 0.0);
			level.addParticle(ParticleTypes.CLOUD, x, pos.getY() + 1.05, z, 0.0, 0.12, 0.0);
		} else {
			level.addParticle(ParticleTypes.BUBBLE, x, pos.getY() + 1.05, z, 0.0, 0.1, 0.0);
		}
		if (random.nextInt(24) == 0) {
			level.playLocalSound(pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.12F, 0.6F + random.nextFloat() * 0.3F, false);
		}
	}
}
