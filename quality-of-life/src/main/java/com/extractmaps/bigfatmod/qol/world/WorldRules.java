package com.extractmaps.bigfatmod.qol.world;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** What happens in the world is the same for all its players, so these are game rules and not in our settings screen. */
public final class WorldRules {
	public static final GameRule<Boolean> XP_CLUSTERS = rule("xp_clusters", GameRuleCategory.DROPS);
	public static final GameRule<Boolean> EASY_HARVEST = rule("easy_harvest", GameRuleCategory.PLAYER);
	public static final GameRule<Boolean> VEIN_MINING = rule("vein_mining", GameRuleCategory.PLAYER);
	public static final GameRule<Boolean> GRAVESTONES = rule("gravestones", GameRuleCategory.PLAYER);

	public static final GameRule<Boolean> VILLAGER_NAMES = rule("villager_names", GameRuleCategory.MOBS);
	/** Whether maps may show where monsters are. */
	public static final GameRule<Boolean> MONSTERS_ON_MAP = rule("monsters_on_map", GameRuleCategory.PLAYER);

	private WorldRules() {
	}

	public static void init() {
	}

	public static boolean isOn(ServerLevel level, GameRule<Boolean> rule) {
		return level.getGameRules().get(rule);
	}

	private static GameRule<Boolean> rule(String name, GameRuleCategory category) {
		return GameRuleBuilder.forBoolean(true).category(category).buildAndRegister(QualityOfLife.id(name));
	}
}
