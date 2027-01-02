package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.client.hud.HudPart;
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
		for (ClientOption option : ClientOption.all()) {
			String saved = properties.getProperty(option.key());
			option.reset();
			if (saved != null) {
				option.load(saved);
			}
		}
		for (HudPart part : HudPart.values()) {
			part.load(properties.getProperty(part.key(), ""));
		}
	}

	public static void set(Setting setting, boolean on) {
		set(setting, Boolean.toString(on));
	}

	public static void set(ClientOption option, String value) {
		option.load(value);
		save();
	}

	public static void save() {
		Properties properties = new Properties();
		for (ClientOption option : ClientOption.all()) {
			properties.setProperty(option.key(), option.save());
		}
		for (HudPart part : HudPart.values()) {
			properties.setProperty(part.key(), part.save());
		}
		try (Writer writer = Files.newBufferedWriter(file())) {
			properties.store(writer, "The Big Fat Mod: Quality of Life. These can also be changed in the game, with the gear button in the pause menu.");
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not write {}", file(), e);
		}
	}
}
