package com.extractmaps.bigfatmod.client;

import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import com.extractmaps.bigfatmod.tool.ScannerItem;
import com.extractmaps.bigfatmod.tool.GuideTabletItem;
import com.extractmaps.bigfatmod.client.far.DroneRenderer;
import com.extractmaps.bigfatmod.far.FarMenu;
import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.client.far.StarRenderer;
import com.extractmaps.bigfatmod.client.far.FarScreen;
import com.extractmaps.bigfatmod.client.FluidBlockRenderer.Room;
import com.extractmaps.bigfatmod.client.network.CellWorkbenchScreen;
import com.extractmaps.bigfatmod.client.network.DriveBayScreen;
import com.extractmaps.bigfatmod.client.network.NetworkModels;
import com.extractmaps.bigfatmod.client.network.NetworkScreen;
import com.extractmaps.bigfatmod.client.network.DispatcherScreen;
import com.extractmaps.bigfatmod.client.network.FabricatorRenderer;
import com.extractmaps.bigfatmod.client.network.FabricatorScreen;
import com.extractmaps.bigfatmod.client.network.JobsScreen;
import com.extractmaps.bigfatmod.client.network.LogisticsScreen;
import com.extractmaps.bigfatmod.client.network.MachineTerminalScreen;
import com.extractmaps.bigfatmod.client.network.MainframeScreen;
import com.extractmaps.bigfatmod.client.network.MonitorRenderer;
import com.extractmaps.bigfatmod.crafting.MainframeMenu;
import com.extractmaps.bigfatmod.logistics.Logistics;
import com.extractmaps.bigfatmod.terminal.MachineTerminalMenu;
import com.extractmaps.bigfatmod.terminal.Orders;
import com.extractmaps.bigfatmod.client.network.StockDisplayRenderer;
import com.extractmaps.bigfatmod.client.network.TerminalScreen;
import com.extractmaps.bigfatmod.client.network.TransferPortScreen;
import com.extractmaps.bigfatmod.fluid.TankBlock;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.LowPowerWarning;
import com.extractmaps.bigfatmod.network.NetworkMenu;
import com.extractmaps.bigfatmod.progression.ProgressionTip;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import com.extractmaps.bigfatmod.terminal.TerminalKind;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class BigFatModClient implements ClientModInitializer {
	private static final SystemToast.SystemToastId TIP = new SystemToast.SystemToastId(8000L);
	private static final SystemToast.SystemToastId LOW_POWER = new SystemToast.SystemToastId();

	private static final int SHOW_BROKEN_MILLIS = 10_000;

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

		TerminalMenu.rowsOnScreen = TerminalScreen::rowsOnScreen;
		for (TerminalKind kind : TerminalKind.values()) {
			registerScreen(kind.menu(), TerminalScreen::new);
		}

		registerScreen(ModMenus.NETWORK, NetworkScreen::new);
		registerScreen(ModMenus.DRIVE_BAY, DriveBayScreen::new);
		registerScreen(ModMenus.TRANSFER_PORT, TransferPortScreen::new);
		registerScreen(ModMenus.CELL_WORKBENCH, CellWorkbenchScreen::new);
		for (Logistics kind : Logistics.values()) {
			registerScreen(kind.menu(), LogisticsScreen::new);
		}

		registerScreen(ModMenus.DISPATCHER, DispatcherScreen::new);
		registerScreen(ModMenus.FABRICATOR, FabricatorScreen::new);
		registerScreen(ModMenus.MAINFRAME, MainframeScreen::new);
		registerScreen(ModMenus.MACHINE_TERMINAL, MachineTerminalScreen::new);
		for (FarKind kind : FarKind.values()) {
			registerScreen(kind.menu(), FarScreen::new);
		}

		register(ModBlockEntities.STARFORGE, StarRenderer::new);
		register(ModBlockEntities.DRONE_DOCK, DroneRenderer::new);
		GuideTabletItem.open = GuideScreen::open;
		ClientPlayNetworking.registerGlobalReceiver(ScannerItem.Broken.TYPE, (broken, context) -> {
			try (Gizmos.TemporaryCollection ignored = context.client().collectPerTickGizmos()) {
				for (BlockPos pos : broken.places()) {
					Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(0xFFE04040, 3.0F, 0x40E04040)).setAlwaysOnTop().persistForMillis(SHOW_BROKEN_MILLIS);
				}
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(FarMenu.Lines.TYPE, (lines, context) -> {
			if (context.player().containerMenu instanceof FarMenu menu && menu.containerId == lines.menu()) {
				menu.receive(lines);
			}
		});
		register(ModBlockEntities.FABRICATOR, FabricatorRenderer::new);
		register(ModBlockEntities.MAINFRAME, MonitorRenderer::new);
		ClientPlayNetworking.registerGlobalReceiver(Orders.Craftable.TYPE, (update, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == update.menu()) {
				menu.receive(update);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Orders.Plan.TYPE, (plan, context) -> TerminalScreen.receive(context.client(), plan));
		ClientPlayNetworking.registerGlobalReceiver(MainframeMenu.Jobs.TYPE, (jobs, context) -> {
			if (context.client().gui.screen() instanceof JobsScreen screen) {
				screen.receive(jobs.mainframes());
			} else if (context.player().containerMenu instanceof MainframeMenu menu && menu.containerId == jobs.menu()) {
				menu.receive(jobs);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(MachineTerminalMenu.Lines.TYPE, (lines, context) -> {
			if (context.player().containerMenu instanceof MachineTerminalMenu menu && menu.containerId == lines.menu()) {
				menu.receive(lines);
			}
		});
		register(ModBlockEntities.STOCK_DISPLAY, StockDisplayRenderer::new);
		NetworkModels.register();
		ClientPlayNetworking.registerGlobalReceiver(TerminalMenu.Update.TYPE, (update, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == update.menu()) {
				menu.receive(update);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(NetworkMenu.Report.TYPE, (report, context) -> {
			if (context.player().containerMenu instanceof NetworkMenu menu && menu.containerId == report.menu()) {
				menu.receive(report);
			}
		});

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

	private static <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(MenuType<M> type, MenuScreens.ScreenConstructor<M, S> screen) {
		// Several menus can share a screen, but the registry wants a separate object for each.
		MenuScreens.ScreenConstructor<M, S> separate = (menu, inventory, title) -> screen.create(menu, inventory, title);
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)BuiltInClientRegistries.MENU_SCREEN, type, separate);
	}

	private static void showToast(Minecraft minecraft, SystemToast.SystemToastId id, Component title, Component text) {
		SystemToast.addOrUpdate(minecraft.gui.toastManager(), id, title, text);
	}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
