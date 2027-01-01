package com.extractmaps.bigfatmod.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/**
 * What each player can choose for themselves. The settings screen of the quality of life mod finds this class under the entry point
 * {@code bigfatmod:settings} and shows it as the Technology tab.
 */
public class TechnologySettings implements Supplier<List<Map<String, Object>>> {
	private static final String TEXT = "options.bigfatmod.technology.";
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bigfatmod-technology.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	enum Effects {
		ALL,
		FEWER,
		NONE
	}

	enum Numbers {
		SHORT,
		FULL
	}

	private static class Values {
		double machineSounds = 0.6;
		Effects effects = Effects.ALL;
		Numbers numbers = Numbers.SHORT;
		boolean tips = true;
		boolean lowPower = true;
	}

	private static Values values = load();

	public static float machineVolume() {
		return (float)values.machineSounds;
	}

	/** Chance that a working machine shows a particle when it gets the chance to. */
	public static float effectChance() {
		return switch (values.effects) {
			case ALL -> 1.0F;
			case FEWER -> 0.25F;
			case NONE -> 0.0F;
		};
	}

	public static boolean fullNumbers() {
		return values.numbers == Numbers.FULL;
	}

	public static boolean showTips() {
		return values.tips;
	}

	public static boolean warnLowPower() {
		return values.lowPower;
	}

	@Override
	public List<Map<String, Object>> get() {
		return List.of(
			setting("machines", "machine_sounds", "slider", List.of(0, 1, 0.1), () -> values.machineSounds, value -> values.machineSounds = ((Number)value).doubleValue()),
			choice("machines", "effects", Effects.values(), () -> values.effects, value -> values.effects = value),
			choice("machines", "numbers", Numbers.values(), () -> values.numbers, value -> values.numbers = value),
			setting("help", "tips", "switch", List.of(), () -> values.tips, value -> values.tips = (Boolean)value),
			setting("help", "low_power", "switch", List.of(), () -> values.lowPower, value -> values.lowPower = (Boolean)value)
		);
	}

	private static <T extends Enum<T>> Map<String, Object> choice(String group, String name, T[] options, Supplier<T> get, Consumer<T> set) {
		List<String> keys = java.util.Arrays.stream(options).map(option -> key(name, option)).toList();
		return setting(group, name, "choice", keys, () -> key(name, get.get()), value -> set.accept(options[keys.indexOf(value)]));
	}

	private static String key(String name, Enum<?> option) {
		return TEXT + name + "." + option.name().toLowerCase(java.util.Locale.ROOT);
	}

	private static Map<String, Object> setting(String group, String name, String type, List<?> options, Supplier<Object> get, Consumer<Object> set) {
		Consumer<Object> setAndSave = value -> {
			set.accept(value);
			save();
		};
		return Map.of(
			"tab", "technology",
			"group", TEXT + "group." + group,
			"label", TEXT + name,
			"description", TEXT + name + ".description",
			"type", type,
			"options", options,
			"get", get,
			"set", setAndSave
		);
	}

	private static Values load() {
		try {
			if (Files.exists(FILE)) {
				Values loaded = GSON.fromJson(Files.readString(FILE), Values.class);
				if (loaded != null && loaded.effects != null && loaded.numbers != null) {
					return loaded;
				}
			}
		} catch (IOException | JsonParseException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not read {}, so its settings are back to normal", FILE, e);
		}

		return new Values();
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(values));
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not save {}", FILE, e);
		}
	}
}
