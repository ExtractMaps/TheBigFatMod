package com.extractmaps.bigfatmod.qol.client.hud;

import com.extractmaps.bigfatmod.qol.client.Setting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** The parts of the screen that a player can move. Each is held by a side or a corner of the screen, so that it stays there when the window changes its size. */
public enum HudPart {
	MINIMAP(Setting.MINIMAP, 1, 0, 1, -6, 6),
	LOOK_AT_PANEL(Setting.LOOK_AT_PANEL, 0.5F, 0, 0.5F, 0, 2),
	PICKUP_LIST(Setting.PICKUP_LIST, 1, 1, 1, 0, -40),
	INVENTORY(Setting.INVENTORY_HUD, 0, 0, 0, 6, 6),
	ARMOR(Setting.ARMOR_HUD, 0.5F, 1, 0, 95, -2),
	EFFECTS(Setting.EFFECTS_HUD, 1, 0, 1, -6, 6);

	private static final float SMALLEST = 0.5F;
	private static final float LARGEST = 2;
	/** The screen for moving draws the parts itself. */
	static boolean moving;

	/** What is in a part. */
	public interface Content {
		/**
		 * @param example true for something to show in the screen for moving, even if there is nothing to show now
		 * @return the width and the height, or null if there is nothing to show
		 */
		int @Nullable [] measure(Minecraft client, boolean example);

		/** Draws what was measured last, from 0, 0 on. */
		void draw(GuiGraphicsExtractor graphics, Minecraft client);
	}

	private final Setting setting;
	private final float[] normal;
	/** The point of the screen that holds it: 0 is left or top, 0.5 is the middle and 1 is right or bottom. */
	private float screenX;
	private float screenY;
	/** The point of the part that is held. Upwards it is always the same as {@link #screenY}. */
	private float ownX;
	private float offsetX;
	private float offsetY;
	private float scale;
	private boolean moved;
	private Content content;
	@Nullable
	private ScreenRectangle last;

	HudPart(Setting setting, float screenX, float screenY, float ownX, float offsetX, float offsetY) {
		this.setting = setting;
		this.normal = new float[] {screenX, screenY, ownX, offsetX, offsetY};
		this.reset();
	}

	public void setContent(Content content) {
		this.content = content;
	}

	public Setting setting() {
		return this.setting;
	}

	public boolean isMoved() {
		return this.moved;
	}

	/** Where it was drawn last, or null if it was not. */
	@Nullable
	public ScreenRectangle last() {
		return this.last;
	}

	/** The side of the screen that holds it: 0 for left, 0.5 for the middle and 1 for right. */
	public float side() {
		return this.screenX;
	}

	/** True if it is at the top right, where the game puts the effects. */
	boolean isTopRight() {
		return this.screenX == 1 && this.screenY == 0;
	}

	public void reset() {
		this.screenX = this.normal[0];
		this.screenY = this.normal[1];
		this.ownX = this.normal[2];
		this.offsetX = this.normal[3];
		this.offsetY = this.normal[4];
		this.scale = 1;
		this.moved = false;
	}

	public String key() {
		return "position_" + this.name().toLowerCase(Locale.ROOT);
	}

	public Component label() {
		return Component.translatable("hud.bigfatmod." + this.name().toLowerCase(Locale.ROOT));
	}

	public String save() {
		return this.moved ? this.screenX + "," + this.screenY + "," + this.ownX + "," + this.offsetX + "," + this.offsetY + "," + this.scale : "";
	}

	public void load(String saved) {
		this.reset();
		String[] parts = saved.split(",");
		if (parts.length != 6) {
			return;
		}
		float[] numbers = new float[6];
		try {
			for (int i = 0; i < 6; i++) {
				numbers[i] = Float.parseFloat(parts[i].trim());
				if (!Float.isFinite(numbers[i])) {
					return;
				}
			}
		} catch (NumberFormatException e) {
			return;
		}
		this.screenX = Math.clamp(numbers[0], 0, 1);
		this.screenY = Math.clamp(numbers[1], 0, 1);
		this.ownX = Math.clamp(numbers[2], 0, 1);
		this.offsetX = numbers[3];
		this.offsetY = numbers[4];
		this.scale = Math.clamp(numbers[5], SMALLEST, LARGEST);
		this.moved = true;
	}

	/** Called for each frame of the game. Hidden below the whole F3 screen, but not for the few lines of it that a player can have on all the time. */
	public void extract(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		this.last = null;
		Screen screen = client.gui.screen();
		if (!moving && this.setting.isOn() && client.level != null && client.player != null && !client.debugEntries.isOverlayVisible()
			&& (screen == null || screen instanceof ChatScreen || this != LOOK_AT_PANEL)) {
			this.draw(graphics, client, false);
		}
	}

	@Nullable
	ScreenRectangle draw(GuiGraphicsExtractor graphics, Minecraft client, boolean example) {
		int[] size = this.content.measure(client, example);
		if (size == null) {
			this.last = null;
			return null;
		}
		float width = size[0] * this.scale;
		float height = size[1] * this.scale;
		float x = this.screenX * graphics.guiWidth() + this.offsetX - this.ownX * width;
		float y = this.screenY * graphics.guiHeight() + this.offsetY - this.screenY * height;
		if (!this.moved) {
			y += HudDefaults.down(this, client, graphics, x, width);
		}
		x = Math.round(Math.clamp(x, 0, Math.max(0, graphics.guiWidth() - width)));
		y = Math.round(Math.clamp(y, 0, Math.max(0, graphics.guiHeight() - height)));
		this.last = new ScreenRectangle((int)x, (int)y, Mth.ceil(width), Mth.ceil(height));

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(this.scale, this.scale);
		this.content.draw(graphics, client);
		graphics.pose().popMatrix();
		return this.last;
	}

	/** Puts its top left corner there, and lets the closest side or corner of the screen hold it. */
	void moveTo(float x, float y, int screenWidth, int screenHeight) {
		if (this.last == null) {
			return;
		}
		float width = this.last.width();
		float height = this.last.height();
		x = Math.clamp(x, 0, Math.max(0, screenWidth - width));
		y = Math.clamp(y, 0, Math.max(0, screenHeight - height));
		this.screenX = third((x + width / 2) / screenWidth);
		this.screenY = third((y + height / 2) / screenHeight);
		this.ownX = this.screenX;
		this.offsetX = x + this.ownX * width - this.screenX * screenWidth;
		this.offsetY = y + this.screenY * height - this.screenY * screenHeight;
		this.moved = true;
	}

	private static float third(float part) {
		return part < 1 / 3F ? 0 : part > 2 / 3F ? 1 : 0.5F;
	}

	void resize(double steps) {
		float before = this.scale;
		this.scale = Math.clamp(Math.round(this.scale * 10 + Math.signum(steps)) / 10F, SMALLEST, LARGEST);
		this.moved |= before != this.scale;
	}

	float scale() {
		return this.scale;
	}
}
