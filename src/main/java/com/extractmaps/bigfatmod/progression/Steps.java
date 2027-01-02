package com.extractmaps.bigfatmod.progression;

import com.extractmaps.bigfatmod.BigFatMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Steps of Progression that come from doing something, instead of from having an item. */
public final class Steps {
	/** The name of the one thing that such a step needs. */
	private static final String DONE = "done";
	private static final int NEAR = 32;

	private Steps() {
	}

	/** @param step such as {@code network/large_core} */
	public static void finish(ServerPlayer player, String step) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(BigFatMod.id(step));
		if (holder != null) {
			player.getAdvancements().award(holder, DONE);
		}
	}

	public static boolean isFinished(ServerPlayer player, String step) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(BigFatMod.id(step));
		return holder == null || player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	/** For everyone who stands near a place. */
	public static void finishNear(ServerLevel level, BlockPos pos, String step) {
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(pos, NEAR)) {
				finish(player, step);
			}
		}
	}
}
