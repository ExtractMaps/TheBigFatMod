package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.storage.CellFilter;
import com.extractmaps.bigfatmod.storage.CellWorkbenchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The cell on the left, and what may go into it on the right. */
public class CellWorkbenchScreen extends PanelScreen<CellWorkbenchMenu> {
	public CellWorkbenchScreen(CellWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
	}

	private Component text(String name) {
		return Component.translatable("gui.bigfatmod.cell_workbench." + name);
	}

	@Override
	public void init() {
		super.init();
		this.addSideButton(
			6,
			Component.empty(),
			() -> new ItemStack(this.menu.filter().except() ? Items.BARRIER : Items.HOPPER),
			() -> this.text(this.menu.filter().except() ? "except.hint" : "only.hint"),
			() -> this.press(CellWorkbenchMenu.BUTTON_EXCEPT)
		);
		this.addSideButton(28, Component.empty(), () -> new ItemStack(Items.WRITABLE_BOOK), () -> this.text("contents"), () -> this.press(CellWorkbenchMenu.BUTTON_CONTENTS));
		this.addSideButton(50, Component.empty(), () -> new ItemStack(Items.LAVA_BUCKET), () -> this.text("clear"), () -> this.press(CellWorkbenchMenu.BUTTON_CLEAR));
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		CellFilter filter = this.menu.filter();
		boolean empty = this.menu.cell().isEmpty();
		if (!empty) {
			CellBar.draw(graphics, this.font, this.menu.cell(), CellWorkbenchMenu.CELL_X, 46, 46);
		}

		Component text = this.text(empty ? "no_cell" : filter.keys().isEmpty() ? "anything" : filter.except() ? "except" : "only");
		graphics.text(this.font, text, this.imageWidth - 8 - this.font.width(text), this.inventoryLabelY, ScreenParts.TEXT_COLOR, false);
	}
}
