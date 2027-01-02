package com.extractmaps.bigfatmod.qol.test;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

/** Fills the Technology tab like the technology mod does, when that isn't there itself. */
public class TestSettings implements Supplier<List<Map<String, Object>>> {
	static Object machineSounds = true;
	static Object pipeDetail = "low";
	static Object drawDistance = 0.3;

	@Override
	public List<Map<String, Object>> get() {
		if (FabricLoader.getInstance().isModLoaded("bigfatmod")) {
			return List.of();
		}
		Supplier<Object> sounds = () -> machineSounds;
		Consumer<Object> setSounds = value -> machineSounds = value;
		Supplier<Object> detail = () -> pipeDetail;
		Consumer<Object> setDetail = value -> pipeDetail = value;
		Supplier<Object> distance = () -> drawDistance;
		Consumer<Object> setDistance = value -> drawDistance = value;
		return List.of(
			setting("Machine Sounds", "switch", List.of(), sounds, setSounds),
			setting("Pipe Detail", "choice", List.of("low", "high"), detail, setDetail),
			setting("Draw Distance", "slider", List.of(0, 2, 0.1), distance, setDistance)
		);
	}

	private static Map<String, Object> setting(String label, String type, List<?> options, Supplier<Object> get, Consumer<Object> set) {
		return Map.of("tab", "technology", "group", "Machines", "label", label, "description", "For the test", "type", type, "options", options, "get", get, "set", set);
	}
}
