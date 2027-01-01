package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.tech.ClutchBlock;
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
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BigFatModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(RotatingModels::register);

		register(ModBlockEntities.SHAFT, RotatingModels.SHAFT, state -> List.of(positive(state.getValue(ShaftBlock.AXIS))), false);
		register(ModBlockEntities.GEARBOX, RotatingModels.SHAFT, state -> List.of(Direction.EAST, Direction.UP, Direction.SOUTH), false);
		register(
			ModBlockEntities.COG,
			state -> state.is(ModBlocks.LARGE_COG) ? RotatingModels.LARGE_COG : RotatingModels.SMALL_COG,
			state -> List.of(positive(state.getValue(ShaftBlock.AXIS))),
			true
		);
		register(ModBlockEntities.CLUTCH, RotatingModels.SHAFT, state -> List.of(positive(state.getValue(ClutchBlock.AXIS))), false);
		register(ModBlockEntities.HAND_CRANK, RotatingModels.HAND_CRANK, state -> List.of(state.getValue(HandCrankBlock.FACING)), false);
		register(ModBlockEntities.WATER_WHEEL, RotatingModels.WATER_WHEEL, state -> List.of(positive(state.getValue(WaterWheelBlock.AXIS))), true);
		register(ModBlockEntities.WINDMILL_HUB, context -> new WindmillRenderer());
		register(ModBlockEntities.MILLSTONE, RotatingModels.MILLSTONE_ROTOR, state -> List.of(Direction.UP), false);
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, ModMenus.MILLSTONE, MillstoneScreen::new);
	}

	private static Direction positive(Direction.Axis axis) {
		return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
	}

	private static <T extends RotationBlockEntity> void register(
		BlockEntityType<T> type, ExtraModelKey<BlockStateModel> model, Function<BlockState, List<Direction>> axes, boolean largerThanBlock
	) {
		register(type, state -> model, axes, largerThanBlock);
	}

	private static <T extends RotationBlockEntity> void register(
		BlockEntityType<T> type, Function<BlockState, ExtraModelKey<BlockStateModel>> model, Function<BlockState, List<Direction>> axes, boolean largerThanBlock
	) {
		register(type, context -> new RotatingBlockRenderer<>(model, axes, largerThanBlock));
	}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
