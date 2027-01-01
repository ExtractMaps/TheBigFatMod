package com.extractmaps.bigfatmod.qol.client.camera;

import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.Setting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Flies the camera around while the player stays where they are. Nothing of it is sent to the server. */
public final class Freecam {
	private static final double ACCELERATION = 0.16;
	private static final double SPRINT = 3;
	private static final double DRAG = 0.7;
	private static final float TURN = 0.15F;

	private static boolean on;
	@Nullable
	private static Level level;
	private static Vec3 position = Vec3.ZERO;
	private static Vec3 oldPosition = Vec3.ZERO;
	private static Vec3 speed = Vec3.ZERO;
	private static float yRot;
	private static float xRot;
	private static Input keys = Input.EMPTY;

	private Freecam() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(Freecam::tick);
	}

	public static boolean isOn() {
		return on;
	}

	private static void tick(Minecraft client) {
		while (Keys.FREECAM.consumeClick()) {
			if (on) {
				stop(client);
			} else if (Setting.FREECAM.isOn() && client.player != null && !client.player.isDeadOrDying()) {
				start(client);
			}
		}
		if (!on) {
			return;
		}
		// Come back at once when the player is in danger or somewhere else.
		if (client.player == null || client.level != level || client.player.isDeadOrDying() || client.player.hurtTime > 0 || !Setting.FREECAM.isOn()) {
			stop(client);
			return;
		}
		move(client);
	}

	private static void start(Minecraft client) {
		on = true;
		level = client.level;
		position = client.player.getEyePosition();
		oldPosition = position;
		speed = Vec3.ZERO;
		yRot = client.player.getYRot();
		xRot = client.player.getXRot();
		keys = Input.EMPTY;
		client.gui.hud.setOverlayMessage(Component.translatable("message.bigfatmod.freecam", Keys.FREECAM.getTranslatedKeyMessage()), false);
	}

	private static void stop(Minecraft client) {
		on = false;
		level = null;
		client.gui.hud.setOverlayMessage(Component.translatable("message.bigfatmod.freecam_off"), false);
	}

	private static void move(Minecraft client) {
		double forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
		double left = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
		double up = (keys.jump() ? 1 : 0) - (keys.shift() ? 1 : 0);
		Vec3 push = new Vec3(left, 0, forward).normalize().yRot(-yRot * Mth.DEG_TO_RAD).add(0, up, 0);
		speed = speed.scale(DRAG).add(push.scale(ACCELERATION * (keys.sprint() ? SPRINT : 1)));
		oldPosition = position;
		position = position.add(speed);

		// There is nothing to see further away than the game draws.
		double most = client.options.getEffectiveRenderDistance() * 16;
		Vec3 away = position.subtract(client.player.getEyePosition());
		if (away.length() > most) {
			position = client.player.getEyePosition().add(away.normalize().scale(most));
		}
	}

	/** Takes the keys for walking, so that the player doesn't walk. */
	public static void setKeys(Input pressed) {
		keys = pressed;
	}

	public static void turn(double x, double y) {
		yRot += (float)x * TURN;
		xRot = Math.clamp(xRot + (float)y * TURN, -90, 90);
	}

	public static Vec3 position(float partialTicks) {
		return oldPosition.lerp(position, partialTicks);
	}

	public static float yRot() {
		return yRot;
	}

	public static float xRot() {
		return xRot;
	}

	/** Inside of a block everything around it has to be drawn, or the world has holes. */
	public static boolean isInBlock() {
		return level != null && level.getBlockState(BlockPos.containing(position)).isSolidRender();
	}
}
