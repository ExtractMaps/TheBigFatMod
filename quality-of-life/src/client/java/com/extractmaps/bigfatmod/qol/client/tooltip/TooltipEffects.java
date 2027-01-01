package com.extractmaps.bigfatmod.qol.client.tooltip;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.ClientSettings;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.jspecify.annotations.Nullable;

/** The moving parts of a tooltip that a texture can't do, because they depend on its size: lights on the frame and specks behind the text. */
public final class TooltipEffects {
	/** From the text to the coloured line of the frame. */
	private static final int FRAME = 4;
	/** From the text to the outside of the corners. */
	private static final int CORNER = 12;
	/** From the cursor to the outside of the corners. The arrow itself covers the first part of it. */
	private static final int CURSOR_SPACE = 10;
	private static final int LIGHT_LENGTH = 26;

	private TooltipEffects() {
	}

	/**
	 * @param titleHeight height of the item's name, or 0 to draw no line below it
	 */
	public static void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int titleHeight, @Nullable Identifier style) {
		ItemTier tier = tier(style);
		if (tier == null) {
			return;
		}

		if (titleHeight > 0) {
			divider(graphics, x, y + titleHeight, width, tier.color());
		}

		if (ClientSettings.tooltipAnimations()) {
			double seconds = Util.getMillis() / 1000.0;
			specks(graphics, tier, x, y, width, height, seconds);
			lights(graphics, tier, x - FRAME, y - FRAME, width + 2 * FRAME, height + 2 * FRAME, seconds);
		}
	}

	/** Moves a tooltip so that its corners are not cut off, if it is small enough for that. */
	public static Vector2ic keepOnScreen(Vector2ic position, int width, int height, int screenWidth, int screenHeight, @Nullable Identifier style) {
		if (tier(style) == null) {
			return position;
		}
		return new Vector2i(keepInside(position.x(), width, screenWidth), keepInside(position.y(), height, screenHeight));
	}

	/** Where the text of a tooltip starts next to the cursor: to the right of it with some space between, or to the left if there is no room. */
	public static int besideCursor(int normal, int cursor, int width, int screenWidth, @Nullable Identifier style) {
		if (tier(style) == null) {
			return normal;
		}
		int right = cursor + CORNER + CURSOR_SPACE;
		int left = cursor - CORNER - CURSOR_SPACE - width;
		return right + width + CORNER <= screenWidth || left < CORNER ? right : left;
	}

	private static int keepInside(int start, int size, int screenSize) {
		int last = screenSize - size - CORNER;
		return last < CORNER ? start : Math.clamp(start, CORNER, last);
	}

	@Nullable
	private static ItemTier tier(@Nullable Identifier style) {
		if (style != null && style.getNamespace().equals(QualityOfLife.NAMESPACE)) {
			for (ItemTier tier : ItemTier.values()) {
				if (tier.style().equals(style)) {
					return tier;
				}
			}
		}
		return null;
	}

	/** A line that fades out to the right. */
	private static void divider(GuiGraphicsExtractor graphics, int x, int y, int width, int color) {
		int steps = 16;
		for (int i = 0; i < steps; i++) {
			int from = x + width * i / steps;
			int to = x + width * (i + 1) / steps;
			if (to > from) {
				graphics.fill(from, y, to, y + 1, alpha(color, 0.75F * (1.0F - (float)i / steps)));
			}
		}
	}

	/** Lights that run around the frame with a fading tail. */
	private static void lights(GuiGraphicsExtractor graphics, ItemTier tier, int x, int y, int width, int height, double seconds) {
		int count = switch (tier) {
			case COMMON -> 0;
			case UNCOMMON, RARE -> 1;
			case EPIC, LEGENDARY -> 2;
			case ARTIFACT -> 3;
		};
		int around = 2 * (width + height) - 4;
		double head = seconds * (30 + 8 * tier.ordinal());
		for (int light = 0; light < count; light++) {
			for (int i = 0; i < LIGHT_LENGTH; i++) {
				int at = Math.floorMod(Mth.floor(head) - i + around * light / count, around);
				float strength = 1.0F - (float)i / LIGHT_LENGTH;
				int color = alpha(i < 4 ? 0xFFFFFF : lighter(tier.color()), 0.9F * strength * strength);
				int px;
				int py;
				if (at < width) {
					px = x + at;
					py = y;
				} else if (at < width + height - 1) {
					px = x + width - 1;
					py = y + at - width + 1;
				} else if (at < 2 * width + height - 2) {
					px = x + width - 1 - (at - width - height + 2);
					py = y + height - 1;
				} else {
					px = x;
					py = y + height - 1 - (at - 2 * width - height + 3);
				}
				graphics.fill(px, py, px + 1, py + 1, color);
			}
		}
	}

	/** Small specks behind the text: falling leaves, twinkling frost, drifting stars, gold dust or rising embers. */
	private static void specks(GuiGraphicsExtractor graphics, ItemTier tier, int x, int y, int width, int height, double seconds) {
		if (tier == ItemTier.COMMON) {
			return;
		}

		int count = Math.clamp(width * height / 700, 4, 16);
		for (int i = 0; i < count; i++) {
			double life = 2.2 + 1.8 * random(i, 1);
			double age = seconds / life + random(i, 2);
			int round = Mth.floor(age);
			float part = (float)(age - round);
			double startX = random(i * 31 + round, 3);
			double startY = random(i * 31 + round, 4);
			double sway = Math.sin(part * 5 + i) * 3;
			double px = startX * width;
			double py = startY * height;
			switch (tier) {
				case UNCOMMON -> {
					px += sway * 1.5;
					py += part * 16 - 8;
				}
				case EPIC -> {
					px += sway;
					py -= part * 10 - 5;
				}
				case ARTIFACT -> {
					px += sway;
					py = height - part * (0.4 + 0.6 * startY) * height;
				}
				default -> {
				}
			}

			int left = x + Mth.floor(px);
			int top = y + Mth.floor(py);
			if (left < x - 1 || left > x + width || top < y - 1 || top > y + height) {
				continue;
			}

			float strength = (float)Math.sin(part * Math.PI) * 0.5F;
			graphics.fill(left, top, left + 1, top + 1, alpha(lighter(tier.color()), strength));
			boolean twinkles = tier == ItemTier.RARE || tier == ItemTier.LEGENDARY;
			if (twinkles && part > 0.3F && part < 0.7F) {
				int arm = alpha(tier.color(), strength * 0.6F);
				graphics.fill(left - 1, top, left, top + 1, arm);
				graphics.fill(left + 1, top, left + 2, top + 1, arm);
				graphics.fill(left, top - 1, left + 1, top, arm);
				graphics.fill(left, top + 1, left + 1, top + 2, arm);
			} else if (tier == ItemTier.UNCOMMON) {
				graphics.fill(left + 1, top, left + 2, top + 1, alpha(tier.color(), strength * 0.7F));
			}
		}
	}

	/** Always the same number from 0 to 1 for the same speck, so that it does not jump between frames. */
	private static double random(int speck, int use) {
		int h = speck * 0x9E3779B9 + use * 0x85EBCA6B;
		h = (h ^ h >>> 15) * 0xC2B2AE35;
		h = (h ^ h >>> 13) * 0x27D4EB2F;
		return ((h ^ h >>> 16) & 0xFFFF) / 65536.0;
	}

	private static int lighter(int color) {
		return color >> 1 & 0x7F7F7F | 0x808080;
	}

	private static int alpha(int color, float alpha) {
		return Math.clamp((int)(alpha * 255), 0, 255) << 24 | color & 0xFFFFFF;
	}
}
