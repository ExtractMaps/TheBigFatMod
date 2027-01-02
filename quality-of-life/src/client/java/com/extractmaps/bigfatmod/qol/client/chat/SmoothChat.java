package com.extractmaps.bigfatmod.qol.client.chat;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/** Lets the chat glide up when a message arrives. */
public final class SmoothChat {
	private static final float TIME = 180;
	private static final int MOST_LINES = 5;
	private static long start;
	private static float lines;
	private static final float BOX = 16;
	private static long boxStart;
	@Nullable
	private static Object box;

	private SmoothChat() {
	}

	public static void added(int newLines) {
		// A message that comes while the chat is still moving goes on from there.
		lines = Math.min(left() + newLines, MOST_LINES);
		start = Util.getMillis();
	}

	/** How many lines the chat still has to move up. */
	private static float left() {
		float part = Math.clamp((Util.getMillis() - start) / TIME, 0, 1);
		return lines * (1 - part) * (1 - part) * (1 - part);
	}

	/** Called again when the window changes its size, which is not an opening. */
	public static void opened(Object screen) {
		if (box != screen) {
			box = screen;
			boxStart = Util.getMillis();
		}
	}

	/** How far down the box for typing still is. */
	public static float boxOffset() {
		float part = Setting.SMOOTH_CHAT.isOn() ? Math.clamp((Util.getMillis() - boxStart) / TIME, 0, 1) : 1;
		return BOX * (1 - part) * (1 - part) * (1 - part);
	}

	/** In pixels. */
	public static float offset() {
		if (!Setting.SMOOTH_CHAT.isOn()) {
			return 0;
		}
		var options = Minecraft.getInstance().options;
		return (float)(left() * 9 * (1 + options.chatLineSpacing().get()) * options.chatScale().get());
	}
}
