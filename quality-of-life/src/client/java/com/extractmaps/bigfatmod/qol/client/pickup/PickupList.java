package com.extractmaps.bigfatmod.qol.client.pickup;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** Lists what the player just picked up at the right side of the screen, with the newest at the bottom. */
public final class PickupList implements HudElement {
	private static final int MOST_LINES = 7;
	private static final int LINE = 18;
	private static final long STAYS = 4000;
	private static final long SLIDES = 250;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private PickupList() {
	}

	private static final class Entry {
		private final ItemStack stack;
		private final long start;
		private int count;
		private long end;

		private Entry(ItemStack stack, long now) {
			this.stack = stack;
			this.start = now;
		}

		/** How much of it is on the screen: it slides in, stays and slides out. */
		private float shown(long now) {
			return Math.clamp(Math.min(now - this.start, this.end - now) / (float)SLIDES, 0, 1);
		}
	}

	public static void init() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, QualityOfLife.id("pickup_list"), new PickupList());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(ENTRIES::clear));
	}

	public static void add(ItemStack stack, int count) {
		if (!Setting.PICKUP_LIST.isOn() || stack.isEmpty() || count <= 0) {
			return;
		}
		long now = Util.getMillis();
		ENTRIES.removeIf(entry -> entry.end <= now);
		Entry entry = ENTRIES.stream().filter(other -> ItemStack.isSameItemSameComponents(other.stack, stack)).findFirst().orElse(null);
		if (entry == null) {
			entry = new Entry(stack.copyWithCount(1), now);
			ENTRIES.add(entry);
			if (ENTRIES.size() > MOST_LINES) {
				ENTRIES.removeFirst();
			}
		}
		entry.count += count;
		entry.end = now + STAYS;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (ENTRIES.isEmpty()) {
			return;
		}
		if (!Setting.PICKUP_LIST.isOn()) {
			ENTRIES.clear();
			return;
		}
		long now = Util.getMillis();
		ENTRIES.removeIf(entry -> entry.end <= now);

		Minecraft client = Minecraft.getInstance();
		// The subtitles for sounds are in the same corner.
		int bottom = graphics.guiHeight() - (client.options.showSubtitles().get() ? 96 : 28);
		for (int i = ENTRIES.size() - 1; i >= 0; i--) {
			Entry entry = ENTRIES.get(i);
			float shown = entry.shown(now);
			bottom -= LINE;
			draw(graphics, client.font, entry, shown, bottom);
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, Font font, Entry entry, float shown, int y) {
		int color = ItemTier.of(entry.stack).color();
		Component name = entry.stack.getHoverName().copy().withColor(color);
		String count = "+" + entry.count;
		int width = 4 + font.width(count) + 4 + font.width(name) + 4 + 16 + 5;
		int right = graphics.guiWidth() + Math.round(width * (1 - shown));
		int left = right - width;

		// The plate gets lighter to the left.
		int steps = 8;
		for (int i = 0; i < steps; i++) {
			graphics.fill(left + width * i / steps, y, left + width * (i + 1) / steps, y + LINE - 1, (0x60 + 0x68 * (i + 1) / steps) << 24 | 0x101216);
		}
		graphics.fill(right - 2, y, right, y + LINE - 1, 0xFF000000 | color);

		graphics.text(font, count, left + 4, y + 5, 0xFFFFFFFF);
		graphics.text(font, name, left + 8 + font.width(count), y + 5, 0xFF000000 | color);
		graphics.fakeItem(entry.stack, right - 21, y);
	}
}
