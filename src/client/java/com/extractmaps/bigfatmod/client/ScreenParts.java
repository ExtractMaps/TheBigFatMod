package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** What the screens of our machines have in common. */
public final class ScreenParts {
	/** Empty panels, with the smaller parts to the right of them. */
	static final Identifier PANEL = BigFatMod.id("textures/gui/container/device.png");
	static final Identifier TALL_PANEL = BigFatMod.id("textures/gui/container/device_tall.png");
	public static final int ARROW_X = 57;
	public static final int ARROW_Y = 45;
	public static final int ARROW_WIDTH = 62;
	public static final int ARROW_HEIGHT = 15;
	public static final int TEXT_COLOR = 0xFF404040;
	public static final int WARNING_COLOR = 0xFFA32222;
	static final int FLAME_SIZE = 14;
	private static final int PARTS_U = 176;

	private ScreenParts() {
	}

	private static void part(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, PANEL, x, y, u, v, width, height, 256, 256);
	}

	/** The long arrow, filled from the left. Progress goes from 0 to 1. */
	public static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, float progress) {
		drawArrow(graphics, x, y, ARROW_WIDTH, progress);
	}

	/** The same arrow with a shorter shaft. */
	public static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, int width, float progress) {
		int cut = ARROW_WIDTH - width;
		part(graphics, x, y, PARTS_U + cut, 16, width, ARROW_HEIGHT);
		part(graphics, x, y, PARTS_U + cut, 0, Mth.ceil(progress * width), ARROW_HEIGHT);
	}

	/** An empty panel of any size, in the same style as the ones of the game. */
	public static void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		int right = x + width;
		int bottom = y + height;
		graphics.fill(x + 2, y, right - 3, bottom, 0xFF000000);
		graphics.fill(x, y + 2, right, bottom - 3, 0xFF000000);
		graphics.fill(x + 1, y + 1, right - 2, bottom - 2, 0xFF000000);
		graphics.fill(x + 2, y + 2, right - 1, bottom - 1, 0xFF000000);
		graphics.fill(x + 3, y + 3, right - 1, bottom - 1, 0xFF555555);
		graphics.fill(x + 1, y + 1, right - 3, bottom - 3, 0xFFFFFFFF);
		graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFC6C6C6);
	}

	/** A thin bar that gets yellow and red when it is nearly full. */
	public static void drawFill(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float fill) {
		drawPower(graphics, x, y, width, height, 0.0F, false);
		int length = Mth.ceil(Math.clamp(fill, 0.0F, 1.0F) * width);
		graphics.fill(x, y, x + length, y + height, fill >= 1.0F ? 0xFFC83232 : fill >= 0.75F ? 0xFFE8A030 : 0xFF57A639);
	}

	/** Small text in the corner of a slot, as the game writes counts. */
	public static void drawAmount(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font, String text, int x, int y) {
		float scale = font.width(text) <= 12 ? 1.0F : 0.6F;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + 17 - font.width(text) * scale, y + 17 - 8 * scale);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, 0xFFFFFFFF, true);
		graphics.pose().popMatrix();
	}

	/** Around a slot at this place. */
	public static void drawSlot(GuiGraphicsExtractor graphics, int x, int y, boolean large) {
		if (large) {
			part(graphics, x - 5, y - 5, PARTS_U + 18, 32, 26, 26);
		} else {
			part(graphics, x - 1, y - 1, PARTS_U, 32, 18, 18);
		}
	}

	/** Burns down from 1 to 0. */
	static void drawFlame(GuiGraphicsExtractor graphics, int x, int y, float left) {
		part(graphics, x, y, PARTS_U + 44, 32, FLAME_SIZE, FLAME_SIZE);
		int burning = Mth.ceil(left * FLAME_SIZE);
		int top = FLAME_SIZE - burning;
		part(graphics, x, y + top, PARTS_U + 58, 32 + top, FLAME_SIZE, burning);
	}

	/** A sunken box that fills with power, upwards or to the right. */
	public static void drawPower(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float fill, boolean upwards) {
		graphics.fill(x - 1, y - 1, x + width, y, 0xFF373737);
		graphics.fill(x - 1, y - 1, x, y + height, 0xFF373737);
		graphics.fill(x, y + height, x + width + 1, y + height + 1, 0xFFFFFFFF);
		graphics.fill(x + width, y, x + width + 1, y + height + 1, 0xFFFFFFFF);
		graphics.fill(x, y, x + width, y + height, 0xFF8B8B8B);
		int length = Mth.ceil(Math.clamp(fill, 0.0F, 1.0F) * (upwards ? height : width));
		if (length == 0) {
			return;
		}

		int left = x;
		int top = upwards ? y + height - length : y;
		int right = upwards ? x + width : x + length;
		int bottom = y + height;
		graphics.fill(left, top, right, bottom, 0xFF3F8FE0);
		if (upwards) {
			graphics.fill(left, top, left + 2, bottom, 0xFF62B4F4);
			graphics.fill(right - 2, top, right, bottom, 0xFF2F62B8);
			graphics.fill(left, top, right, top + 1, 0xFFA6E4FF);
			for (int line = bottom - 5; line > top; line -= 5) {
				graphics.fill(left, line, right, line + 1, 0x40102040);
			}
		} else {
			graphics.fill(left, top, right, top + 3, 0xFF62B4F4);
			graphics.fill(left, bottom - 3, right, bottom, 0xFF2F62B8);
			graphics.fill(right - 1, top, right, bottom, 0xFFA6E4FF);
			for (int line = left + 7; line < right; line += 8) {
				graphics.fill(line, top, line + 1, bottom, 0x40102040);
			}
		}
	}

	/** The machine at one and a half times its usual size. */
	public static void drawIcon(GuiGraphicsExtractor graphics, Block machine, int centerX, int y) {
		drawIcon(graphics, new ItemStack(machine), centerX, y);
	}

	public static void drawIcon(GuiGraphicsExtractor graphics, ItemStack icon, int centerX, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX - 12, y);
		graphics.pose().scale(1.5F, 1.5F);
		graphics.fakeItem(icon, 0, 0);
		graphics.pose().popMatrix();
	}

	/** Short or in full, as the player likes it. */
	public static String number(long value) {
		return TechnologySettings.fullNumbers() ? String.format(Locale.ROOT, "%,d", value) : Power.shortNumber(value);
	}

	public static boolean isOver(int mouseX, int mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
