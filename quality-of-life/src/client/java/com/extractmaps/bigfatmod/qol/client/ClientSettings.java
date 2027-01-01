package com.extractmaps.bigfatmod.qol.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** What a player can switch off, kept in config/bigfatmod-quality-of-life.properties. */
public final class ClientSettings {
	private static boolean tooltips = true;
	private static boolean tooltipAnimations = true;

	private ClientSettings() {
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("bigfatmod-quality-of-life.properties");
		Properties properties = new Properties();
		try {
			if (Files.exists(file)) {
				try (Reader reader = Files.newBufferedReader(file)) {
					properties.load(reader);
				}
			}
			tooltips = Boolean.parseBoolean(properties.getProperty("tooltips", "true"));
			tooltipAnimations = Boolean.parseBoolean(properties.getProperty("tooltip_animations", "true"));

			properties.setProperty("tooltips", Boolean.toString(tooltips));
			properties.setProperty("tooltip_animations", Boolean.toString(tooltipAnimations));
			try (Writer writer = Files.newBufferedWriter(file)) {
				properties.store(writer, "The Big Fat Mod: Quality of Life. Set a line to false to switch it off, then restart the game.");
			}
		} catch (IOException | IllegalArgumentException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not read or write {}", file, e);
		}
	}

	public static boolean tooltips() {
		return tooltips;
	}

	public static boolean tooltipAnimations() {
		return tooltipAnimations;
	}
}
