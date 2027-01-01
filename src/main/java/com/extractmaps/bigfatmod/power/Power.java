package com.extractmaps.bigfatmod.power;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.Locale;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class Power {
	/** How much generators make, in percent of the usual amount. */
	public static final GameRule<Integer> POWER_MADE = GameRuleBuilder.forInteger(100).category(GameRuleCategory.MISC).buildAndRegister(BigFatMod.id("power_made"));

	private Power() {
	}

	public static void init() {
	}

	public static long made(ServerLevel level, long usual) {
		return Math.max(0, usual * level.getGameRules().get(POWER_MADE) / 100);
	}

	/** Such as 950, 42k or 1.24M. */
	public static String shortNumber(long amount) {
		if (amount < 1000) {
			return Long.toString(amount);
		}

		double value = amount;
		String unit = "";
		for (String next : new String[] {"k", "M", "B"}) {
			if (value < 1000) {
				break;
			}

			value /= 1000;
			unit = next;
		}

		// Cut off instead of rounded, so that something nearly full does not look full.
		int decimals = value < 10 ? 2 : value < 100 ? 1 : 0;
		double scale = Math.pow(10, decimals);
		String text = String.format(Locale.ROOT, "%." + decimals + "f", Math.floor(value * scale + 1.0E-6) / scale);
		return (text.contains(".") ? text.replaceAll("\\.?0+$", "") : text) + unit;
	}
}
