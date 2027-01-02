package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.hud.Small;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Shows saved places and the gravestone in the world, where they are, with the distance. Looking at one shows its name too. */
public final class PlaceMarkers {
	private static final int NEAR = 4;
	private static final int LOOKED_AT = 14;

	private PlaceMarkers() {
	}

	public static void extract(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (!Setting.PLACE_MARKERS.isOn() || client.level == null || client.player == null || client.gui.screen() != null) {
			return;
		}
		Camera camera = client.gameRenderer.mainCamera();
		for (Mark mark : Mark.in(client.level.dimension(), client.player.blockPosition())) {
			if (mark.kind() == Mark.Kind.WAYSTONE || !mark.isVisible()) {
				continue;
			}
			Vec3 pos = Vec3.atCenterOf(mark.pos().pos()).add(0, 1, 0);
			Vec3 from = pos.subtract(camera.position());
			var forward = camera.forwardVector();
			if (from.x * forward.x() + from.y * forward.y() + from.z * forward.z() <= 0 || from.length() < NEAR) {
				continue;
			}
			Vec3 point = client.gameRenderer.projectPointToScreen(pos);
			float x = (float)(point.x + 1) / 2 * graphics.guiWidth();
			float y = (float)(1 - point.y) / 2 * graphics.guiHeight();
			if (x < 0 || y < 0 || x > graphics.guiWidth() || y > graphics.guiHeight()) {
				continue;
			}
			mark.draw(graphics, x, y, 0.8F);
			Component distance = Component.translatable("map.bigfatmod.blocks", (int)client.player.position().distanceTo(Vec3.atBottomCenterOf(mark.pos().pos())));
			Small.text(graphics, client.font, distance, x, y + 7, Small.WHITE, 0.5F);
			if (Math.abs(x - graphics.guiWidth() / 2F) < LOOKED_AT && Math.abs(y - graphics.guiHeight() / 2F) < LOOKED_AT) {
				Small.text(graphics, client.font, mark.name(), x, y - 13, Small.WHITE, 0.5F);
			}
		}
	}
}
