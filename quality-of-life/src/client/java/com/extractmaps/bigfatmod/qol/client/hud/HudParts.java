package com.extractmaps.bigfatmod.qol.client.hud;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.map.Minimap;
import com.extractmaps.bigfatmod.qol.client.map.PlaceMarkers;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** Puts our parts between those of the game. */
public final class HudParts {
	private HudParts() {
	}

	public static void init() {
		HudPart.MINIMAP.setContent(new Minimap());
		HudPart.INVENTORY.setContent(new InventoryHud());
		HudPart.ARMOR.setContent(new ArmorHud());
		HudPart.EFFECTS.setContent(new EffectsHud());
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, QualityOfLife.id("place_markers"), PlaceMarkers::extract);
		// The effects go below the minimap, so that one has to come first.
		for (HudPart part : new HudPart[] {HudPart.MINIMAP, HudPart.INVENTORY, HudPart.ARMOR, HudPart.EFFECTS}) {
			HudElementRegistry.attachElementBefore(VanillaHudElements.MOB_EFFECTS, QualityOfLife.id(part.key()), part::extract);
		}
		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, game -> graphics -> {
			if (Setting.EFFECTS_HUD.isOn()) {
				return;
			}
			ScreenRectangle map = HudPart.MINIMAP.isTopRight() ? HudPart.MINIMAP.last() : null;
			graphics.pose().pushMatrix();
			if (map != null) {
				graphics.pose().translate(map.left() - graphics.guiWidth(), 0);
			}
			game.extractRenderState(graphics);
			graphics.pose().popMatrix();
		});
	}
}
