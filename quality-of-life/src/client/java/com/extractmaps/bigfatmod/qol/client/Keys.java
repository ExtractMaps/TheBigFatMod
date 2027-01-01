package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.backpack.OpenRequest;
import com.extractmaps.bigfatmod.qol.world.VeinKey;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

/** Our keys. None of them is used by the game itself, and players can change them in the controls. */
public final class Keys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(QualityOfLife.id("main"));
	public static final KeyMapping ZOOM = key("zoom", InputConstants.KEY_Z);
	public static final KeyMapping FREECAM = key("freecam", InputConstants.KEY_F6);
	public static final KeyMapping VEIN = key("vein", InputConstants.KEY_GRAVE);
	public static final KeyMapping BACKPACK = key("backpack", InputConstants.KEY_B);
	private static boolean veinDown;

	private Keys() {
	}

	static void init() {
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> veinDown = false);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean down = VEIN.isDown() && client.gui.screen() == null;
			if (down != veinDown && client.player != null && ClientPlayNetworking.canSend(VeinKey.TYPE)) {
				veinDown = down;
				ClientPlayNetworking.send(new VeinKey(down));
			}
			while (BACKPACK.consumeClick()) {
				if (client.player != null && ClientPlayNetworking.canSend(OpenRequest.TYPE)) {
					ClientPlayNetworking.send(new OpenRequest());
				}
			}
		});
	}

	private static KeyMapping key(String name, int key) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bigfatmod." + name, key, CATEGORY));
	}
}
