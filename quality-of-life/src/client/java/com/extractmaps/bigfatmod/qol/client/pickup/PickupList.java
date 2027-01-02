package com.extractmaps.bigfatmod.qol.client.pickup;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.hud.HudPart;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lists what the player just picked up at the right side of the screen, with the newest at the bottom. */
public final class PickupList implements HudPart.Content {
	private static final int MOST_LINES = 7;
	private static final int LINE = 18;
	private static final long STAYS = 4000;
	private static final long SLIDES = 250;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	/** What was measured last. */
	private List<Entry> shown = List.of();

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

		private int width(Font font) {
			return 4 + font.width("+" + this.count) + 4 + font.width(this.stack.getHoverName()) + 4 + 16 + 5;
		}

		/** How much of it is on the screen: it slides in, stays and slides out. */
		private float shown(long now) {
			return Math.clamp(Math.min(now - this.start, this.end - now) / (float)SLIDES, 0, 1);
		}
	}

	public static void init() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, QualityOfLife.id("pickup_list"), HudPart.PICKUP_LIST::extract);
		HudPart.PICKUP_LIST.setContent(new PickupList());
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
	public int[] measure(Minecraft client, boolean example) {
		long now = Util.getMillis();
		ENTRIES.removeIf(entry -> entry.end <= now || !Setting.PICKUP_LIST.isOn());
		this.shown = ENTRIES;
		if (ENTRIES.isEmpty() && example) {
			Entry entry = new Entry(new ItemStack(Items.OAK_LOG), now - SLIDES);
			entry.count = 3;
			entry.end = now + STAYS;
			this.shown = List.of(entry);
		}
		int width = 0;
		for (Entry entry : this.shown) {
			width = Math.max(width, entry.width(client.font));
		}
		return this.shown.isEmpty() ? null : new int[] {width, this.shown.size() * LINE};
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		long now = Util.getMillis();
		int widest = 0;
		for (Entry entry : this.shown) {
			widest = Math.max(widest, entry.width(client.font));
		}
		float side = HudPart.PICKUP_LIST.side();
		for (int i = 0; i < this.shown.size(); i++) {
			Entry entry = this.shown.get(i);
			int width = entry.width(client.font);
			// It comes from the side of the screen where the list is. In the middle it just appears.
			int hidden = Math.round(width * (1 - entry.shown(now)) * (side - 0.5F) * 2);
			draw(graphics, client.font, entry, Math.round((widest - width) * side) + hidden, i * LINE);
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, Font font, Entry entry, int left, int y) {
		int color = ItemTier.of(entry.stack).color();
		String count = "+" + entry.count;
		int width = entry.width(font);
		int right = left + width;

		// The plate gets lighter to the left.
		int steps = 8;
		for (int i = 0; i < steps; i++) {
			graphics.fill(left + width * i / steps, y, left + width * (i + 1) / steps, y + LINE - 1, (0x60 + 0x68 * (i + 1) / steps) << 24 | 0x101216);
		}
		graphics.fill(right - 2, y, right, y + LINE - 1, 0xFF000000 | color);

		graphics.text(font, count, left + 4, y + 5, 0xFFFFFFFF);
		graphics.text(font, entry.stack.getHoverName().copy().withColor(color), left + 8 + font.width(count), y + 5, 0xFF000000 | color);
		graphics.fakeItem(entry.stack, right - 21, y);
	}
}
