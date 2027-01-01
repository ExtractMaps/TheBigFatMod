package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.BigFatMod;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** How strict a world is about channels. */
public enum ChannelRule {
	NORMAL(1),
	LOOSE(4),
	OFF(1_000_000);

	public static final GameRule<ChannelRule> RULE = GameRuleBuilder.forEnum(NORMAL).category(GameRuleCategory.MISC).buildAndRegister(BigFatMod.id("channels"));

	private final int times;

	ChannelRule(int times) {
		this.times = times;
	}

	/** How many channels there are where there would normally be this many. */
	int channels(int normal) {
		return normal * this.times;
	}

	public static void init() {
	}
}
