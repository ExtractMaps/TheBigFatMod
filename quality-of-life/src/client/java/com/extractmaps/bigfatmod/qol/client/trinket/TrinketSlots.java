package com.extractmaps.bigfatmod.qol.client.trinket;

import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Draws the squares of the trinket slots, which the pictures of the inventory don't have. */
public final class TrinketSlots {
	private static final Identifier SQUARE = Identifier.withDefaultNamespace("container/slot");

	private TrinketSlots() {
	}

	public static void draw(GuiGraphicsExtractor graphics, int left, int top, boolean creative) {
		for (TrinketSlot slot : TrinketSlot.values()) {
			int x = creative ? slot.creativeX : slot.x;
			int y = creative ? slot.creativeY : slot.y;
			graphics.blitSprite(GuiPipeline.TEXTURED, SQUARE, left + x - 1, top + y - 1, 18, 18);
		}
	}
}
