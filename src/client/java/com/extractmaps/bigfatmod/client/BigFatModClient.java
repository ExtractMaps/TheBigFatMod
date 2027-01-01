package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.client.FluidBlockRenderer.Room;
import com.extractmaps.bigfatmod.fluid.TankBlock;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.LowPowerWarning;
import com.extractmaps.bigfatmod.progression.ProgressionTip;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class BigFatModClient implements ClientModInitializer {
	private static final SystemToast.SystemToastId TIP = new SystemToast.SystemToastId(8000L);
	private static final SystemToast.SystemToastId LOW_POWER = new SystemToast.SystemToastId();

	@Override
	public void onInitializeClient() {
		FluidSprites.register();
		register(
			ModBlockEntities.TANK,
			context -> new FluidBlockRenderer<>(state -> new Room(1.6F, state.getValue(TankBlock.DOWN) ? 0.0F : 1.0F, state.getValue(TankBlock.UP) ? 16.0F : 15.0F), false)
		);

		// The registry wants a separate object for each menu, which a plain method reference is not.
		for (Station station : Station.values()) {
			MenuScreens.ScreenConstructor<StationMenu, StationScreen> screen = (menu, inventory, title) -> new StationScreen(station, menu, inventory, title);
			MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, station.menu(), screen);
		}

		for (Device device : Device.values()) {
			MenuScreens.ScreenConstructor<DeviceMenu, DeviceScreen> screen = (menu, inventory, title) -> new DeviceScreen(device, menu, inventory, title);
			MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, device.menu(), screen);
		}

		ClientPlayNetworking.registerGlobalReceiver(ProgressionTip.TYPE, (tip, context) -> {
			if (TechnologySettings.showTips()) {
				showToast(context.client(), TIP, Component.translatable("gui.bigfatmod.tip"), Component.translatable(tip.textKey()));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(LowPowerWarning.TYPE, (warning, context) -> {
			if (TechnologySettings.warnLowPower()) {
				showToast(context.client(), LOW_POWER, Component.translatable("gui.bigfatmod.low_power"), warning.machine());
			}
		});
	}

	private static void showToast(Minecraft minecraft, SystemToast.SystemToastId id, Component title, Component text) {
		SystemToast.addOrUpdate(minecraft.gui.toastManager(), id, title, text);
	}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
