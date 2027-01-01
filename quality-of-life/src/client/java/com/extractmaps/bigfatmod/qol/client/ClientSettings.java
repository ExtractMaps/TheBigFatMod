package com.extractmaps.bigfatmod.qol.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Keeps the settings in config/bigfatmod-quality-of-life.properties. */
public final class ClientSettings {
	private ClientSettings() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("bigfatmod-quality-of-life.properties");
	}

	public static void load() {
		Properties properties = new Properties();
		if (Files.exists(file())) {
			try (Reader reader = Files.newBufferedReader(file())) {
				properties.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				LoggerFactory.getLogger("bigfatmod").warn("Could not read {}", file(), e);
			}
		}
		for (Setting setting : Setting.values()) {
			setting.set(Boolean.parseBoolean(properties.getProperty(setting.key(), "true")));
		}
	}

	public static void set(Setting setting, boolean on) {
		setting.set(on);
		save();
	}

	private static void save() {
		Properties properties = new Properties();
		for (Setting setting : Setting.values()) {
			properties.setProperty(setting.key(), Boolean.toString(setting.isOn()));
		}
		try (Writer writer = Files.newBufferedWriter(file())) {
			properties.store(writer, "The Big Fat Mod: Quality of Life. These can also be changed in the game, with the gear button in the pause menu.");
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not write {}", file(), e);
		}
	}
}
