package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.hud.HudParts;
import com.extractmaps.bigfatmod.qol.client.look.LookAtPanel;
import com.extractmaps.bigfatmod.qol.client.map.WorldMapper;
import com.extractmaps.bigfatmod.qol.client.pickup.PickupList;
import com.extractmaps.bigfatmod.qol.client.preview.ContainerPreview;
import com.extractmaps.bigfatmod.qol.client.sort.SortButtons;
import com.extractmaps.bigfatmod.qol.client.tooltip.DurabilityBar;
import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import com.extractmaps.bigfatmod.qol.client.trinket.BackpackLayer;
import com.extractmaps.bigfatmod.qol.client.waystone.WaystoneScreen;
import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import com.extractmaps.bigfatmod.qol.waystone.WaystoneList;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class QualityOfLifeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		FavouriteWorlds.load();
		Keys.init();
		SettingsScreen.addButtons();
		Tooltips.init();
		ContainerPreview.init();
		DurabilityBar.init();
		WorldMapper.init();
		HudParts.init();
		LookAtPanel.init();
		PickupList.init();
		SortButtons.init();
		Freecam.init();
		BackpackLayer.init();
		ClientPlayNetworking.registerGlobalReceiver(WaystoneList.TYPE, (list, context) -> context.client().gui.setScreen(new WaystoneScreen(list)));
	}
}
