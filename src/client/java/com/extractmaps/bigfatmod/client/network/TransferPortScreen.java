package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.TransferPortBlockEntity;
import com.extractmaps.bigfatmod.network.TransferPortMenu;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Cells go in on the left, and come out on the right when they are done. */
public class TransferPortScreen extends PanelScreen<TransferPortMenu> {
	private static final int ARROW_X = 58;
	private static final int ARROW_Y = 38;
	private static final int ARROW_WIDTH = 60;

	public TransferPortScreen(TransferPortMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
	}

	private Component direction() {
		return Component.translatable("gui.bigfatmod.transfer." + (this.menu.fills() ? "fill" : "empty"));
	}

	@Override
	public void init() {
		super.init();
		this.addSideButton(
			6,
			Component.empty(),
			() -> new ItemStack(this.menu.fills() ? ModItems.ITEM_CELLS.get(1) : ModBlocks.NEXUS_CORE),
			() -> Component.translatable("gui.bigfatmod.transfer." + (this.menu.fills() ? "fill" : "empty") + ".hint"),
			() -> this.press(0)
		);
	}

	private boolean isBusy() {
		for (int slot = 0; slot < TransferPortBlockEntity.INPUTS; slot++) {
			if (this.menu.getSlot(slot).hasItem()) {
				return this.menu.state() == NetworkState.ONLINE;
			}
		}

		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		ScreenParts.drawArrow(graphics, this.leftPos + ARROW_X, this.topPos + ARROW_Y, ARROW_WIDTH, this.isBusy() ? Util.getMillis() % 2000 / 2000.0F : 0.0F);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		this.drawCentered(graphics, this.direction(), this.imageWidth / 2, 24, ScreenParts.TEXT_COLOR);
		NetworkState state = this.menu.state();
		if (state != NetworkState.ONLINE) {
			this.drawProblem(graphics, state.text(), state.hint(), this.imageWidth / 2, 58);
		}
	}
}
