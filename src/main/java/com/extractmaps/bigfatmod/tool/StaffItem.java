package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.terminal.ChargedItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Hits much harder while it has power. */
public class StaffItem extends PoweredItem {
	public static final int EXTRA_DAMAGE = 9;

	public StaffItem(Item.Properties properties) {
		super(100_000, 1000, properties);
	}

	@Override
	public float getAttackDamageBonus(Entity victim, float damage, DamageSource source) {
		return source.getDirectEntity() instanceof LivingEntity attacker && this.isCharged(attacker, attacker.getMainHandItem()) ? EXTRA_DAMAGE : 0.0F;
	}

	private boolean isCharged(LivingEntity user, ItemStack stack) {
		return user.hasInfiniteMaterials() || ChargedItem.power(stack) >= this.cost;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker.level() instanceof ServerLevel level && this.isCharged(attacker, stack)) {
			if (!attacker.hasInfiniteMaterials()) {
				ChargedItem.use(stack, this.cost);
			}
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.6), target.getZ(), 16, 0.3, 0.4, 0.3, 0.3);
			level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.7F);
			if (attacker instanceof ServerPlayer player) {
				Steps.finish(player, "far_end/charged_staff");
			}
		}
	}
}
