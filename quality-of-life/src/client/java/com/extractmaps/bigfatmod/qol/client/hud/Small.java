package com.extractmaps.bigfatmod.qol.client.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small text. */
public final class Small {
	public static final float SCALE = 0.75F;
	public static final int WHITE = 0xFFFFFFFF;
	public static final int GREEN = 0xFF86E070;
	public static final int YELLOW = 0xFFFFC74A;
	public static final int RED = 0xFFFF6A50;

	private Small() {
	}

	/** @param align 0 if x is the left end of the text, 0.5 for the middle and 1 for the right end */
	public static void text(GuiGraphicsExtractor graphics, Font font, Component text, float x, float y, int color, float align) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x - align * font.width(text) * SCALE, y);
		graphics.pose().scale(SCALE, SCALE);
		graphics.text(font, text, 0, 0, color);
		graphics.pose().popMatrix();
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, String text, float x, float y, int color, float align) {
		text(graphics, font, Component.literal(text), x, y, color, align);
	}

	/** The colour for how much is left of a tool: more than half, more than a fifth, or little. */
	public static int leftColor(float part) {
		return part > 0.5F ? GREEN : part > 0.2F ? YELLOW : RED;
	}
}
