package com.extractmaps.bigfatmod.qol.client.worlds;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelSummary;
import org.slf4j.LoggerFactory;

/** Worlds with a star are at the top of the list and can't be deleted. Keeps the names of their folders in config/bigfatmod-favourite-worlds.txt. */
public final class FavouriteWorlds {
	public static final int STAR = 9;
	private static final Identifier FULL = QualityOfLife.id("world_list/star");
	private static final Identifier EMPTY = QualityOfLife.id("world_list/star_empty");
	private static final Identifier EMPTY_HIGHLIGHTED = QualityOfLife.id("world_list/star_empty_highlighted");
	private static final Set<String> FOLDERS = new TreeSet<>();

	private FavouriteWorlds() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("bigfatmod-favourite-worlds.txt");
	}

	public static void load() {
		try {
			if (Files.exists(file())) {
				FOLDERS.addAll(Files.readAllLines(file()));
			}
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not read {}", file(), e);
		}
	}

	public static boolean isFavourite(String folder) {
		return Setting.FAVOURITE_WORLDS.isOn() && FOLDERS.contains(folder);
	}

	public static void toggle(String folder) {
		if (!FOLDERS.remove(folder)) {
			FOLDERS.add(folder);
		}
		try {
			Files.write(file(), FOLDERS);
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not write {}", file(), e);
		}
	}

	/** Favourites first, and otherwise in the order they had. */
	public static List<LevelSummary> sorted(List<LevelSummary> worlds) {
		List<LevelSummary> sorted = new ArrayList<>(worlds);
		sorted.sort(Comparator.comparing(world -> !isFavourite(world.getLevelId())));
		return sorted;
	}

	public static void drawStar(GuiGraphicsExtractor graphics, int x, int y, String folder, boolean rowHovered) {
		boolean favourite = isFavourite(folder);
		boolean hovered = isOver(x, y, graphics.mouseX(), graphics.mouseY());
		if (favourite || rowHovered || hovered) {
			graphics.blitSprite(GuiPipeline.TEXTURED, favourite ? FULL : hovered ? EMPTY_HIGHLIGHTED : EMPTY, x, y, STAR, STAR);
		}
		if (hovered) {
			Component text = Component.translatable(favourite ? "selectWorld.bigfatmod.unfavourite" : "selectWorld.bigfatmod.favourite");
			graphics.setTooltipForNextFrame(Minecraft.getInstance().font, text, graphics.mouseX(), graphics.mouseY());
		}
	}

	public static boolean isOver(int x, int y, double mouseX, double mouseY) {
		return mouseX >= x - 2 && mouseX < x + STAR + 2 && mouseY >= y - 2 && mouseY < y + STAR + 2;
	}
}
