package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.client.look.LookAtPanel;
import com.extractmaps.bigfatmod.qol.client.pickup.PickupList;
import com.extractmaps.bigfatmod.qol.client.preview.ContainerPreview;
import com.extractmaps.bigfatmod.qol.client.sort.SortButtons;
import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import net.fabricmc.api.ClientModInitializer;

public class QualityOfLifeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		SettingsScreen.addButtons();
		Tooltips.init();
		ContainerPreview.init();
		LookAtPanel.init();
		PickupList.init();
		SortButtons.init();
	}
}
