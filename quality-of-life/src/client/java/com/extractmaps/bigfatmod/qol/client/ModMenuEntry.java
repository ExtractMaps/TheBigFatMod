package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.Map;

/** Puts our settings behind the button of Mod Menu, for this mod and for the main mod. Only Mod Menu loads this class. */
public class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return SettingsScreen::new;
	}

	@Override
	public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
		return Map.of(QualityOfLife.NAMESPACE, parent -> new SettingsScreen(parent, "technology"));
	}
}
