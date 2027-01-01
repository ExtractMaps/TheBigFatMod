package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

/** Models of the moving parts. They are made for a vertical axis, and no block state uses them directly. */
final class RotatingModels {
	private static final Map<String, ExtraModelKey<BlockStateModel>> ALL = new LinkedHashMap<>();

	static final ExtraModelKey<BlockStateModel> SHAFT = key("shaft");
	static final ExtraModelKey<BlockStateModel> HALF_SHAFT = key("half_shaft");
	static final ExtraModelKey<BlockStateModel> HAND_CRANK = key("hand_crank");
	static final ExtraModelKey<BlockStateModel> WATER_WHEEL = key("water_wheel");
	static final ExtraModelKey<BlockStateModel> MILLSTONE_ROTOR = key("millstone_rotor");
	static final ExtraModelKey<BlockStateModel> SMALL_COG = key("small_cog");
	static final ExtraModelKey<BlockStateModel> LARGE_COG = key("large_cog");
	static final ExtraModelKey<BlockStateModel> WINDMILL_HUB = key("windmill_hub");
	static final ExtraModelKey<BlockStateModel> WINDMILL_SAIL = key("windmill_sail");
	static final ExtraModelKey<BlockStateModel> PRESS_HEAD = key("press_head");
	static final ExtraModelKey<BlockStateModel> MIXER_PADDLES = key("mixer_paddles");
	static final ExtraModelKey<BlockStateModel> SAW_BLADE = key("saw_blade");
	static final ExtraModelKey<BlockStateModel> DRILL_HEAD = key("drill_head");
	static final ExtraModelKey<BlockStateModel> STEAM_ENGINE_WHEEL = key("steam_engine_wheel");
	static final ExtraModelKey<BlockStateModel> STEAM_HAMMER_HEAD = key("steam_hammer_head");

	private RotatingModels() {
	}

	private static ExtraModelKey<BlockStateModel> key(String name) {
		ExtraModelKey<BlockStateModel> key = ExtraModelKey.create(() -> "bigfatmod " + name);
		ALL.put(name, key);
		return key;
	}

	static void register(ModelLoadingPlugin.Context context) {
		ALL.forEach((name, key) -> context.addModel(key, SimpleUnbakedExtraModel.blockStateModel(BigFatMod.id("block/" + name))));
	}
}
