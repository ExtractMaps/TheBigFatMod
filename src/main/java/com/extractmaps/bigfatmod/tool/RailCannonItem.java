package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shoots dense matter through everything in a line, or a nugget at the first thing it meets. */
public class RailCannonItem extends PoweredItem {
	private static final int RANGE = 64;
	private static final int COOLDOWN = 15;
	public static final float MATTER_DAMAGE = 24.0F;
	public static final float NUGGET_DAMAGE = 9.0F;

	public RailCannonItem(Item.Properties properties) {
		super(200_000, 2000, properties);
	}

	/** Dense matter first. */
	private static ItemStack findAmmo(Inventory inventory) {
		ItemStack found = ItemStack.EMPTY;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.is(ModItems.DENSE_MATTER)) {
				return stack;
			} else if (found.isEmpty() && stack.is(ConventionalItemTags.NUGGETS)) {
				found = stack;
			}
		}
		return found;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			this.shoot(serverPlayer, player.getItemInHand(hand));
		}
		return InteractionResult.CONSUME;
	}

	private void shoot(ServerPlayer player, ItemStack stack) {
		ItemStack ammo = findAmmo(player.getInventory());
		if (ammo.isEmpty() && !player.isCreative()) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.cannon.no_ammo"));
			return;
		}
		if (!this.takePower(player, stack)) {
			return;
		}
		boolean matter = ammo.isEmpty() || ammo.is(ModItems.DENSE_MATTER);
		ammo.consume(1, player);
		player.getCooldowns().addCooldown(stack, COOLDOWN);

		ServerLevel level = player.level();
		Vec3 from = player.getEyePosition();
		Vec3 way = player.getLookAngle();
		Vec3 end = level.clip(new ClipContext(from, from.add(way.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		List<LivingEntity> targets = level.getEntitiesOfClass(
				LivingEntity.class,
				new AABB(from, end).inflate(1),
				target -> target != player && target.isAlive() && !target.isSpectator() && player.canAttack(target) && target.getBoundingBox().inflate(0.2).clip(from, end).isPresent()
			)
			.stream()
			.sorted(Comparator.comparingDouble(target -> target.distanceToSqr(from)))
			.toList();
		Vec3 to = end;
		if (!matter && !targets.isEmpty()) {
			targets = targets.subList(0, 1);
			to = targets.getFirst().getBoundingBox().inflate(0.2).clip(from, to).orElse(to);
		}
		for (LivingEntity target : targets) {
			target.hurtServer(level, level.damageSources().playerAttack(player), matter ? MATTER_DAMAGE : NUGGET_DAMAGE);
		}
		double length = from.distanceTo(to);
		for (double d = 1.5; d < length; d += 0.5) {
			Vec3 at = from.add(way.scale(d)).add(0, -0.15, 0);
			level.sendParticles(matter ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		level.playSound(null, player.blockPosition(), matter ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, matter ? 0.6F : 1.0F, 1.6F);
		Steps.finish(player, "far_end/rail_cannon");
	}
}
