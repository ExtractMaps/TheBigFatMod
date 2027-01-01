package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.tech.MillstoneMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<MillstoneMenu> MILLSTONE = Registry.register(
		BuiltInRegistries.MENU, BigFatMod.id("millstone"), new MenuType<>(MillstoneMenu::new, FeatureFlags.VANILLA_SET)
	);

	private ModMenus() {
	}

	public static void init() {
	}
}
