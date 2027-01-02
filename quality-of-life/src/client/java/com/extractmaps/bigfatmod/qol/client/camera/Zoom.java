package com.extractmaps.bigfatmod.qol.client.camera;

import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** Zooms in while the key is held. The mouse wheel changes how far. */
public final class Zoom {
	private static final double START = 4;
	private static final double LEAST = 1.5;
	private static final double MOST = 40;
	private static final double STEP = 1.25;
	/** Higher is faster. */
	private static final double SPEED = 14;

	private static double wanted = START;
	private static double factor = 1;
	private static long lastFrame;

	private Zoom() {
	}

	public static boolean isHeld() {
		Minecraft client = Minecraft.getInstance();
		return Setting.ZOOM.isOn() && Keys.ZOOM.isDown() && client.gui.screen() == null && client.player != null;
	}

	/** Called once for every frame, so that the movement is as smooth as the game runs. */
	public static float nextFrame() {
		long now = Util.getMillis();
		double seconds = Math.min((now - lastFrame) / 1000.0, 0.1);
		lastFrame = now;
		boolean held = isHeld();
		if (!held) {
			wanted = START;
		}
		double target = Math.log(held ? wanted : 1);
		double current = Math.log(factor);
		current += (target - current) * (1 - Math.exp(-SPEED * seconds));
		factor = Math.abs(target - current) < 0.001 ? Math.exp(target) : Math.exp(current);
		return (float)factor;
	}

	/** How many times larger everything looks right now. */
	public static double factor() {
		return factor;
	}

	/** True if the wheel was used for the zoom, and so may not change the selected item. */
	public static boolean scroll(double amount) {
		if (!isHeld()) {
			return false;
		}
		wanted = Math.clamp(wanted * Math.pow(STEP, Math.signum(amount)), LEAST, MOST);
		return true;
	}
}
