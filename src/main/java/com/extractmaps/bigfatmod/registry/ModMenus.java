package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.network.DriveBayMenu;
import com.extractmaps.bigfatmod.network.NetworkMenu;
import com.extractmaps.bigfatmod.network.TransferPortMenu;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import com.extractmaps.bigfatmod.storage.CellWorkbenchMenu;
import com.extractmaps.bigfatmod.terminal.TerminalKind;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final Map<Device, MenuType<DeviceMenu>> DEVICES = new EnumMap<>(Device.class);
	public static final MenuType<StationMenu> FIREBOX = station("firebox", Station.FIREBOX);
	public static final MenuType<StationMenu> BOILER = station("boiler", Station.BOILER);

	public static final Map<TerminalKind, MenuType<TerminalMenu>> TERMINALS = new EnumMap<>(TerminalKind.class);
	public static final MenuType<NetworkMenu> NETWORK = register("network", (id, inventory) -> new NetworkMenu(id));
	public static final MenuType<DriveBayMenu> DRIVE_BAY = register("drive_bay", DriveBayMenu::new);
	public static final MenuType<TransferPortMenu> TRANSFER_PORT = register("transfer_port", TransferPortMenu::new);
	public static final MenuType<CellWorkbenchMenu> CELL_WORKBENCH = register("cell_workbench", CellWorkbenchMenu::new);

	static {
		for (TerminalKind kind : TerminalKind.values()) {
			TERMINALS.put(kind, register("terminal_" + kind.name().toLowerCase(Locale.ROOT), (id, inventory) -> new TerminalMenu(kind, id, inventory)));
		}

		for (Device device : Device.values()) {
			DEVICES.put(device, register(device.name().toLowerCase(Locale.ROOT), (id, inventory) -> new DeviceMenu(device, id, inventory)));
		}
	}

	private ModMenus() {
	}

	public static void init() {
	}

	private static MenuType<StationMenu> station(String name, Station station) {
		return register(name, (id, inventory) -> new StationMenu(station, id, inventory));
	}

	private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType.MenuSupplier<T> factory) {
		return Registry.register(BuiltInRegistries.MENU, BigFatMod.id(name), new MenuType<>(factory, FeatureFlags.VANILLA_SET));
	}
}
