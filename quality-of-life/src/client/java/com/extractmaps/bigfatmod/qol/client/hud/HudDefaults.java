package com.extractmaps.bigfatmod.qol.client.hud;

import com.extractmaps.bigfatmod.qol.mixin.client.BossHealthOverlayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** Keeps the parts that nobody has moved out of the way of each other and of the game. */
final class HudDefaults {
	private static final int BOSS_BAR = 19;
	private static final int SUBTITLES = 68;
	/** The hunger, the armour and the air above the hotbar. */
	private static final int BARS = 52;

	private HudDefaults() {
	}

	/** How far down a part has to go, or up if it is less than 0. */
	static float down(HudPart part, Minecraft client, GuiGraphicsExtractor graphics, float x, float width) {
		return switch (part) {
			case LOOK_AT_PANEL -> Math.min(((BossHealthOverlayAccessor)client.gui.hud.getBossOverlay()).bigfatmod$events().size() * BOSS_BAR, graphics.guiHeight() / 3);
			case PICKUP_LIST -> client.options.showSubtitles().get() ? -SUBTITLES : 0;
			case EFFECTS -> {
				ScreenRectangle map = HudPart.MINIMAP.last();
				yield map != null && HudPart.MINIMAP.isTopRight() ? map.bottom() : 0;
			}
			// There is no room beside the hotbar in a small window.
			case ARMOR -> x + width > graphics.guiWidth() ? -BARS : 0;
			default -> 0;
		};
	}
}
