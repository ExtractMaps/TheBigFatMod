package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.client.tooltip.Tooltips;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlock;
import com.extractmaps.bigfatmod.tech.ShaftBlock;
import com.extractmaps.bigfatmod.tech.WaterWheelBlock;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BigFatModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		Tooltips.init();
		ModelLoadingPlugin.register(RotatingModels::register);

		register(ModBlockEntities.SHAFT, RotatingModels.SHAFT, state -> List.of(positive(state.getValue(ShaftBlock.AXIS))), false);
		register(ModBlockEntities.GEARBOX, RotatingModels.SHAFT, state -> List.of(Direction.EAST, Direction.UP, Direction.SOUTH), false);
		register(ModBlockEntities.HAND_CRANK, RotatingModels.HAND_CRANK, state -> List.of(state.getValue(HandCrankBlock.FACING)), false);
		register(ModBlockEntities.WATER_WHEEL, RotatingModels.WATER_WHEEL, state -> List.of(positive(state.getValue(WaterWheelBlock.AXIS))), true);
		register(ModBlockEntities.MILLSTONE, RotatingModels.MILLSTONE_ROTOR, state -> List.of(Direction.UP), false);
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, ModMenus.MILLSTONE, MillstoneScreen::new);
	}

	private static Direction positive(Direction.Axis axis) {
		return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
	}

	private static <T extends RotationBlockEntity> void register(
		BlockEntityType<T> type, ExtraModelKey<BlockStateModel> model, Function<BlockState, List<Direction>> axes, boolean largerThanBlock
	) {
		BlockEntityRendererProvider<T, RotatingBlockRenderer.State> provider = context -> new RotatingBlockRenderer<>(model, axes, largerThanBlock);
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
