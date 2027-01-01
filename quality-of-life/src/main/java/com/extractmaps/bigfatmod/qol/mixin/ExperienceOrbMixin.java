package com.extractmaps.bigfatmod.qol.mixin;

import com.extractmaps.bigfatmod.qol.world.WorldRules;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Joins all orbs that are close to each other into one, and gives a player everything in it at once. */
@Mixin(ExperienceOrb.class)
abstract class ExperienceOrbMixin extends Entity {
	/** The game saves the value of an orb as a short. */
	@Unique
	private static final int BIGFATMOD$MOST = Short.MAX_VALUE;
	@Unique
	private static final double BIGFATMOD$REACH = 1.5;

	@Shadow
	private int count;
	@Shadow
	private int age;

	private ExperienceOrbMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Shadow
	public abstract int getValue();

	@Shadow
	protected abstract void setValue(int value);

	/** What the orb is worth in total. The game keeps several orbs of the same value as one with a count. */
	@Unique
	private long bigfatmod$total() {
		return (long)this.getValue() * this.count;
	}

	@Unique
	private boolean bigfatmod$add(long value) {
		long total = this.bigfatmod$total() + value;
		if (total > BIGFATMOD$MOST) {
			return false;
		}
		this.setValue((int)total);
		this.count = 1;
		return true;
	}

	@Inject(method = "tryMergeToExisting", at = @At("HEAD"), cancellable = true)
	private static void bigfatmod$join(ServerLevel level, Vec3 pos, int value, CallbackInfoReturnable<Boolean> callback) {
		if (!WorldRules.isOn(level, WorldRules.XP_CLUSTERS)) {
			return;
		}
		AABB box = AABB.ofSize(pos, 2 * BIGFATMOD$REACH, 2 * BIGFATMOD$REACH, 2 * BIGFATMOD$REACH);
		for (ExperienceOrb orb : level.getEntities(EntityTypeTest.forClass(ExperienceOrb.class), box, orb -> !orb.isRemoved())) {
			ExperienceOrbMixin other = (ExperienceOrbMixin)(Object)orb;
			if (other.bigfatmod$add(value)) {
				other.age = 0;
				callback.setReturnValue(true);
				return;
			}
		}
		callback.setReturnValue(false);
	}

	@Inject(method = "scanForMerges", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$joinNear(CallbackInfo callback) {
		if (!(this.level() instanceof ServerLevel level) || !WorldRules.isOn(level, WorldRules.XP_CLUSTERS)) {
			return;
		}
		List<ExperienceOrb> near = level.getEntities(
			EntityTypeTest.forClass(ExperienceOrb.class), this.getBoundingBox().inflate(BIGFATMOD$REACH), orb -> (Object)orb != this && !orb.isRemoved()
		);
		for (ExperienceOrb orb : near) {
			ExperienceOrbMixin other = (ExperienceOrbMixin)(Object)orb;
			if (this.bigfatmod$add(other.bigfatmod$total())) {
				this.age = Math.min(this.age, other.age);
				orb.discard();
			}
		}
		callback.cancel();
	}

	@Inject(method = "playerTouch", at = @At("HEAD"))
	private void bigfatmod$takeAll(Player player, CallbackInfo callback) {
		if (player instanceof ServerPlayer serverPlayer && WorldRules.isOn(serverPlayer.level(), WorldRules.XP_CLUSTERS)) {
			this.bigfatmod$add(0);
			player.takeXpDelay = 0;
		}
	}
}
