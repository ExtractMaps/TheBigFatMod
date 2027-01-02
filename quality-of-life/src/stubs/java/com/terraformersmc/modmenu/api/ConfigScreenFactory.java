package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/** For the compiler only, see {@link ModMenuApi}. */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
	S create(Screen parent);
}
