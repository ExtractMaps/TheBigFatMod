package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.backpack.OpenRequest;
import com.extractmaps.bigfatmod.qol.client.map.PlaceScreen;
import com.extractmaps.bigfatmod.qol.client.map.WorldMapScreen;
import com.extractmaps.bigfatmod.qol.trinket.UseRequest;
import com.extractmaps.bigfatmod.qol.world.VeinMode;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** Our keys. None of them is used by the game itself, and players can change them in the controls. */
public final class Keys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(QualityOfLife.id("main"));
	public static final KeyMapping ZOOM = key("zoom", InputConstants.KEY_Z);
	public static final KeyMapping FREECAM = key("freecam", InputConstants.KEY_F6);
	public static final KeyMapping VEIN = key("vein", InputConstants.KEY_GRAVE);
	public static final KeyMapping BACKPACK = key("backpack", InputConstants.KEY_B);
	public static final KeyMapping TRINKET = key("trinket", InputConstants.KEY_V);
	public static final KeyMapping MAP = key("map", InputConstants.KEY_M);
	public static final KeyMapping NEW_PLACE = key("new_place", InputConstants.KEY_N);
	public static final KeyMapping INVENTORY = key("inventory_hud", InputConstants.KEY_H);
	/** What the server was last told. It starts with off for everyone. */
	private static boolean veinSent;

	private Keys() {
	}

	static void init() {
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> veinSent = false);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (VEIN.consumeClick()) {
				if (client.player != null) {
					ClientSettings.set(Setting.VEIN_MINING, !Setting.VEIN_MINING.isOn());
					client.player.sendOverlayMessage(Component.translatable("message.bigfatmod.vein_mining_" + (Setting.VEIN_MINING.isOn() ? "on" : "off")));
				}
			}
			boolean vein = Setting.VEIN_MINING.isOn();
			if (vein != veinSent && client.player != null && ClientPlayNetworking.canSend(VeinMode.TYPE)) {
				veinSent = vein;
				ClientPlayNetworking.send(new VeinMode(vein));
			}
			while (MAP.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.gui.setScreen(new WorldMapScreen());
				}
			}
			while (NEW_PLACE.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					PlaceScreen.openHere(client);
				}
			}
			while (INVENTORY.consumeClick()) {
				ClientSettings.set(Setting.INVENTORY_HUD, !Setting.INVENTORY_HUD.isOn());
			}
			while (BACKPACK.consumeClick()) {
				if (client.player != null && ClientPlayNetworking.canSend(OpenRequest.TYPE)) {
					ClientPlayNetworking.send(new OpenRequest());
				}
			}
			while (TRINKET.consumeClick()) {
				if (client.player != null && ClientPlayNetworking.canSend(UseRequest.TYPE)) {
					ClientPlayNetworking.send(new UseRequest());
				}
			}
		});
	}

	private static KeyMapping key(String name, int key) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bigfatmod." + name, key, CATEGORY));
	}
}
