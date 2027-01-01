package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.FabricatorMenu;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FabricatorScreen extends PanelScreen<FabricatorMenu> {
	private static final int ARROW_WIDTH = 32;

	public FabricatorScreen(FabricatorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int y = this.topPos + FabricatorMenu.GRID_Y + 18;
		ScreenParts.drawArrow(graphics, this.leftPos + FabricatorMenu.ARROW_X, y + 1, ARROW_WIDTH, this.menu.progress());
		ScreenParts.drawIcon(graphics, ModBlocks.FABRICATOR, this.leftPos + FabricatorMenu.ARROW_X + 14, y - 25);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		NetworkState state = this.menu.state();
		if (state != NetworkState.ONLINE) {
			this.drawProblem(graphics, state.text(), state.hint(), 130, 62);
		}
	}
}
