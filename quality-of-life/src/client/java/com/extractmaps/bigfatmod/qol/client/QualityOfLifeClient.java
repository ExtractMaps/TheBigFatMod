package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.look.LookAtPanel;
import com.extractmaps.bigfatmod.qol.client.pickup.PickupList;
import com.extractmaps.bigfatmod.qol.client.preview.ContainerPreview;
import com.extractmaps.bigfatmod.qol.client.sort.SortButtons;
import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import net.fabricmc.api.ClientModInitializer;

public class QualityOfLifeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		FavouriteWorlds.load();
		Keys.init();
		SettingsScreen.addButtons();
		Tooltips.init();
		ContainerPreview.init();
		LookAtPanel.init();
		PickupList.init();
		SortButtons.init();
		Freecam.init();
	}
}
