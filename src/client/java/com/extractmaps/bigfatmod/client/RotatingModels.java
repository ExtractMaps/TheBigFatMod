package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

/** Models of the turning parts. They are made for a vertical axis, and no block state uses them directly. */
final class RotatingModels {
	static final ExtraModelKey<BlockStateModel> SHAFT = ExtraModelKey.create(() -> "bigfatmod shaft");
	static final ExtraModelKey<BlockStateModel> HAND_CRANK = ExtraModelKey.create(() -> "bigfatmod hand crank");
	static final ExtraModelKey<BlockStateModel> WATER_WHEEL = ExtraModelKey.create(() -> "bigfatmod water wheel");
	static final ExtraModelKey<BlockStateModel> MILLSTONE_ROTOR = ExtraModelKey.create(() -> "bigfatmod millstone rotor");

	private RotatingModels() {
	}

	static void register(ModelLoadingPlugin.Context context) {
		context.addModel(SHAFT, SimpleUnbakedExtraModel.blockStateModel(BigFatMod.id("block/shaft")));
		context.addModel(HAND_CRANK, SimpleUnbakedExtraModel.blockStateModel(BigFatMod.id("block/hand_crank")));
		context.addModel(WATER_WHEEL, SimpleUnbakedExtraModel.blockStateModel(BigFatMod.id("block/water_wheel")));
		context.addModel(MILLSTONE_ROTOR, SimpleUnbakedExtraModel.blockStateModel(BigFatMod.id("block/millstone_rotor")));
	}
}
