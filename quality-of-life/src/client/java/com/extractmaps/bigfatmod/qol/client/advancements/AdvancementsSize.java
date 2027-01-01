package com.extractmaps.bigfatmod.qol.client.advancements;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Makes the window of the advancements as large as the screen allows, instead of always 252 by 140. */
public final class AdvancementsSize {
	private static final int NORMAL_WIDTH = 252;
	private static final int NORMAL_HEIGHT = 140;
	/** The tabs at the sides and a little space. */
	private static final int BESIDE = 40;
	/** The title and the button of the screen, and the tabs above and below the window. */
	private static final int ABOVE = 56;
	private static final int TEXTURE = 256;
	private static final int SIDE = 9;
	private static final int TOP = 18;

	private AdvancementsSize() {
	}

	public static int width() {
		return Setting.BIG_ADVANCEMENTS.isOn() ? Math.max(NORMAL_WIDTH, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 2 * BESIDE) : NORMAL_WIDTH;
	}

	public static int height() {
		return Setting.BIG_ADVANCEMENTS.isOn() ? Math.max(NORMAL_HEIGHT, Minecraft.getInstance().getWindow().getGuiScaledHeight() - 2 * ABOVE) : NORMAL_HEIGHT;
	}

	public static int insideWidth() {
		return width() - 2 * SIDE;
	}

	public static int insideHeight() {
		return height() - TOP - SIDE;
	}

	/** Draws the normal window with its corners as they are and its edges repeated. */
	public static void drawWindow(GuiGraphicsExtractor graphics, Identifier texture, int x, int y) {
		int width = width();
		int height = height();
		int rightU = NORMAL_WIDTH - SIDE;
		int bottomV = NORMAL_HEIGHT - SIDE;
		int edgeWidth = NORMAL_WIDTH - 2 * SIDE;
		int edgeHeight = NORMAL_HEIGHT - TOP - SIDE;

		for (int done = 0; done < insideWidth(); done += edgeWidth) {
			int part = Math.min(edgeWidth, insideWidth() - done);
			part(graphics, texture, x + SIDE + done, y, SIDE, 0, part, TOP);
			part(graphics, texture, x + SIDE + done, y + height - SIDE, SIDE, bottomV, part, SIDE);
		}
		for (int done = 0; done < insideHeight(); done += edgeHeight) {
			int part = Math.min(edgeHeight, insideHeight() - done);
			part(graphics, texture, x, y + TOP + done, 0, TOP, SIDE, part);
			part(graphics, texture, x + width - SIDE, y + TOP + done, rightU, TOP, SIDE, part);
		}
		part(graphics, texture, x, y, 0, 0, SIDE, TOP);
		part(graphics, texture, x + width - SIDE, y, rightU, 0, SIDE, TOP);
		part(graphics, texture, x, y + height - SIDE, 0, bottomV, SIDE, SIDE);
		part(graphics, texture, x + width - SIDE, y + height - SIDE, rightU, bottomV, SIDE, SIDE);
	}

	private static void part(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, TEXTURE, TEXTURE);
	}
}
