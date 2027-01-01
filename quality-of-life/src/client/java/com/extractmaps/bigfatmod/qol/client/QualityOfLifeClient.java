package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import net.fabricmc.api.ClientModInitializer;

public class QualityOfLifeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSettings.load();
		Tooltips.init();
	}
}
