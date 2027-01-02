package com.terraformersmc.modmenu.api;

import java.util.Map;

/** Only the two methods we use. This is for the compiler and is not in our jar: the real one comes with Mod Menu. */
public interface ModMenuApi {
	default ConfigScreenFactory<?> getModConfigScreenFactory() {
		throw new UnsupportedOperationException();
	}

	default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
		throw new UnsupportedOperationException();
	}
}
