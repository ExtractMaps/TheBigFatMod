package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<ProcessingMenu> MILLSTONE = machine("millstone", Machine.MILLSTONE);
	public static final MenuType<ProcessingMenu> PRESS = machine("press", Machine.PRESS);
	public static final MenuType<ProcessingMenu> MIXER = machine("mixer", Machine.MIXER);
	public static final MenuType<ProcessingMenu> SAW = machine("saw", Machine.SAW);
	public static final MenuType<StationMenu> FIREBOX = station("firebox", Station.FIREBOX);
	public static final MenuType<StationMenu> BOILER = station("boiler", Station.BOILER);
	public static final MenuType<StationMenu> CRUCIBLE = station("crucible", Station.CRUCIBLE);
	public static final MenuType<StationMenu> CASTING_TABLE = station("casting_table", Station.CASTING_TABLE);
	public static final MenuType<StationMenu> STEAM_HAMMER = station("steam_hammer", Station.STEAM_HAMMER);

	private ModMenus() {
	}

	public static void init() {
	}

	private static MenuType<ProcessingMenu> machine(String name, Machine machine) {
		return register(name, (id, inventory) -> new ProcessingMenu(machine, id, inventory));
	}

	private static MenuType<StationMenu> station(String name, Station station) {
		return register(name, (id, inventory) -> new StationMenu(station, id, inventory));
	}

	private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType.MenuSupplier<T> factory) {
		return Registry.register(BuiltInRegistries.MENU, BigFatMod.id(name), new MenuType<>(factory, FeatureFlags.VANILLA_SET));
	}
}
