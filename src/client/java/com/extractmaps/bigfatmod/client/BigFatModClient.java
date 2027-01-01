package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.client.RotatingBlockRenderer.Part;
import com.extractmaps.bigfatmod.client.FluidBlockRenderer.Room;
import com.extractmaps.bigfatmod.fluid.PumpBlock;
import com.extractmaps.bigfatmod.fluid.TankBlock;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import com.extractmaps.bigfatmod.steam.SteamEngineBlock;
import com.extractmaps.bigfatmod.tech.BeltBlock;
import com.extractmaps.bigfatmod.tech.ClutchBlock;
import com.extractmaps.bigfatmod.tech.DrillBlock;
import com.extractmaps.bigfatmod.tech.HandCrankBlock;
import com.extractmaps.bigfatmod.tech.SawBlock;
import com.extractmaps.bigfatmod.tech.ShaftBlock;
import com.extractmaps.bigfatmod.tech.WaterWheelBlock;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BigFatModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(RotatingModels::register);
		FluidSprites.register();

		register(ModBlockEntities.SHAFT, false, state -> List.of(new Part(RotatingModels.SHAFT, positive(state.getValue(ShaftBlock.AXIS)))));
		register(
			ModBlockEntities.COG,
			true,
			state -> List.of(new Part(state.is(ModBlocks.LARGE_COG) ? RotatingModels.LARGE_COG : RotatingModels.SMALL_COG, positive(state.getValue(ShaftBlock.AXIS))))
		);
		register(
			ModBlockEntities.GEARBOX,
			false,
			state -> Stream.of(Direction.EAST, Direction.UP, Direction.SOUTH).map(up -> new Part(RotatingModels.SHAFT, up)).toList()
		);
		register(ModBlockEntities.CLUTCH, false, state -> List.of(new Part(RotatingModels.SHAFT, positive(state.getValue(ClutchBlock.AXIS)))));
		register(ModBlockEntities.HAND_CRANK, false, state -> List.of(new Part(RotatingModels.HAND_CRANK, state.getValue(HandCrankBlock.FACING))));
		register(ModBlockEntities.WATER_WHEEL, true, state -> List.of(new Part(RotatingModels.WATER_WHEEL, positive(state.getValue(WaterWheelBlock.AXIS)))));
		register(ModBlockEntities.WINDMILL_HUB, context -> new WindmillRenderer());

		register(ModBlockEntities.MILLSTONE, false, state -> List.of(new Part(RotatingModels.MILLSTONE_ROTOR, Direction.UP)));
		register(
			ModBlockEntities.PRESS,
			false,
			state -> List.of(new Part(RotatingModels.SHAFT, Direction.UP), new Part(RotatingModels.PRESS_HEAD, Direction.UP, Vec3.ZERO, true))
		);
		register(ModBlockEntities.MIXER, false, state -> List.of(new Part(RotatingModels.MIXER_PADDLES, Direction.UP)));
		register(ModBlockEntities.SAW, true, state -> {
			Direction facing = state.getValue(SawBlock.FACING);
			Vec3 front = facing.getUnitVec3().scale(0.375);
			return List.of(new Part(RotatingModels.HALF_SHAFT, facing), new Part(RotatingModels.SAW_BLADE, facing.getClockWise(), front, false));
		});
		register(ModBlockEntities.DRILL, true, state -> List.of(new Part(RotatingModels.DRILL_HEAD, state.getValue(DrillBlock.FACING))));
		register(ModBlockEntities.BELT, false, state -> List.of(new Part(RotatingModels.SHAFT, state.getValue(BeltBlock.FACING).getClockWise())));

		register(
			ModBlockEntities.PUMP,
			false,
			state -> Stream.of(Direction.EAST, Direction.UP, Direction.SOUTH)
				.filter(up -> up.getAxis() != state.getValue(PumpBlock.FACING).getAxis())
				.map(up -> new Part(RotatingModels.SHAFT, up))
				.toList()
		);
		register(ModBlockEntities.STEAM_ENGINE, false, state -> {
			Direction facing = state.getValue(SteamEngineBlock.FACING);
			return List.of(new Part(RotatingModels.HALF_SHAFT, facing.getOpposite()), new Part(RotatingModels.STEAM_ENGINE_WHEEL, facing));
		});
		register(ModBlockEntities.STEAM_HAMMER, context -> new SteamHammerRenderer());
		register(
			ModBlockEntities.TANK,
			context -> new FluidBlockRenderer<>(state -> new Room(1.6F, state.getValue(TankBlock.DOWN) ? 0.0F : 1.0F, state.getValue(TankBlock.UP) ? 16.0F : 15.0F), false)
		);
		register(ModBlockEntities.CRUCIBLE, context -> new FluidBlockRenderer<>(state -> new Room(3.0F, 3.0F, 13.5F), true));
		register(ModBlockEntities.CASTING_TABLE, context -> new FluidBlockRenderer<>(state -> new Room(3.0F, 9.0F, 11.5F), true));

		for (Station station : Station.values()) {
			MenuScreens.ScreenConstructor<StationMenu, StationScreen> screen = (menu, inventory, title) -> new StationScreen(station, menu, inventory, title);
			MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, station.menu(), screen);
		}

		for (Machine machine : Machine.values()) {
			// The registry wants a separate object for each menu, which a plain method reference is not.
			MenuScreens.ScreenConstructor<ProcessingMenu, ProcessingScreen> screen = (menu, inventory, title) -> new ProcessingScreen(machine, menu, inventory, title);
			MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, machine.menu(), screen);
		}
	}

	private static Direction positive(Direction.Axis axis) {
		return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
	}

	private static <T extends RotationBlockEntity> void register(BlockEntityType<T> type, boolean largerThanBlock, Function<BlockState, List<Part>> parts) {
		register(type, context -> new RotatingBlockRenderer<>(parts, largerThanBlock));
	}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
