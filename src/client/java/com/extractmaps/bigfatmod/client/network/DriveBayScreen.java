package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.DriveBayMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Ten cells, with how full each one is beside it. */
public class DriveBayScreen extends PanelScreen<DriveBayMenu> {
	private static final int BAR_WIDTH = 54;

	public DriveBayScreen(DriveBayMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, DriveBayMenu.INVENTORY_Y + 82);
	}

	@Override
	public void init() {
		super.init();
		for (int i = 0; i < DriveBayMenu.STEPS.length; i++) {
			int id = i;
			int step = DriveBayMenu.STEPS[i];
			this.addSideButton(6 + i * 22, Component.literal(step > 0 ? "+" + step : "" + step), null, () -> Component.translatable("gui.bigfatmod.priority.hint"), () -> this.press(id));
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component priority = Component.translatable("gui.bigfatmod.priority", this.menu.priority());
		graphics.text(this.font, priority, this.imageWidth - 8 - this.font.width(priority), this.titleLabelY, ScreenParts.TEXT_COLOR, false);
		for (int slot = 0; slot < DriveBayBlockEntity.SLOTS; slot++) {
			ItemStack cell = this.menu.getSlot(slot).getItem();
			int x = DriveBayMenu.slotX(slot) + 21;
			int y = DriveBayMenu.slotY(slot);
			if (!cell.isEmpty()) {
				CellBar.draw(graphics, this.font, cell, x, y, BAR_WIDTH);
			}
		}
	}
}
