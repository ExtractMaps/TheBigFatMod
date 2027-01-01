package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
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

	private ModMenus() {
	}

	public static void init() {
	}

	private static MenuType<ProcessingMenu> machine(String name, Machine machine) {
		return register(name, (id, inventory) -> new ProcessingMenu(machine, id, inventory));
	}

	private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType.MenuSupplier<T> factory) {
		return Registry.register(BuiltInRegistries.MENU, BigFatMod.id(name), new MenuType<>(factory, FeatureFlags.VANILLA_SET));
	}
}
