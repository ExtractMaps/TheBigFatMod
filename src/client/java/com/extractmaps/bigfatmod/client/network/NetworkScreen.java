package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.network.NetworkMenu;
import com.extractmaps.bigfatmod.network.NetworkState;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Whether the network works, what it uses, and everything that is in it. */
public class NetworkScreen extends PanelScreen<NetworkMenu> {
	private static final int OK_COLOR = 0xFF2E7D32;
	private static final int BAR_Y = 31;
	private static final int BAR_HEIGHT = 11;
	private static final int LIST_Y = 72;
	private static final int ROW_HEIGHT = 20;
	private static final int ROWS = 4;
	private static final int COLUMNS = 2;
	private static final int COLUMN_WIDTH = 80;

	private int scrolled;

	public NetworkScreen(NetworkMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, LIST_Y + ROWS * ROW_HEIGHT + 8);
		// There are no slots on it.
		this.inventoryLabelY = -10000;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		NetworkMenu.Report report = this.menu.report();
		if (report != null) {
			this.scrolled = Math.clamp(this.scrolled - (int)Math.signum(scrollY), 0, Math.max(0, Math.ceilDiv(report.rows().size(), COLUMNS) - ROWS));
		}

		return true;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, ScreenParts.TEXT_COLOR, false);
		NetworkMenu.Report report = this.menu.report();
		if (report == null) {
			return;
		}

		NetworkMenu.Numbers numbers = report.numbers();
		NetworkState state = NetworkState.values()[numbers.state()];
		if (state == NetworkState.ONLINE) {
			graphics.text(this.font, state.text(), 8, 18, OK_COLOR, false);
		} else {
			this.drawProblem(graphics, state.text(), state.hint(), 8 + this.font.width(state.text()) / 2, 18);
		}

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		ScreenParts.drawPower(graphics, 9, BAR_Y, 158, BAR_HEIGHT, (float)numbers.power() / Math.max(1, numbers.capacity()), false);
		Component stored = Component.translatable("gui.bigfatmod.power_of", ScreenParts.number(numbers.power()), ScreenParts.number(numbers.capacity()));
		graphics.text(this.font, stored, (this.imageWidth - this.font.width(stored)) / 2, BAR_Y + 2, 0xFFFFFFFF, true);
		graphics.text(this.font, Component.translatable("gui.bigfatmod.network.use", ScreenParts.number(numbers.use())), 8, 47, ScreenParts.TEXT_COLOR, false);
		Component channels = Component.translatable("gui.bigfatmod.network.channels", numbers.channels());
		graphics.text(this.font, channels, this.imageWidth - 8 - this.font.width(channels), 47, ScreenParts.TEXT_COLOR, false);
		Component core = numbers.coreBlocks() == 0 ? Component.translatable("gui.bigfatmod.network.no_core") : Component.translatable("gui.bigfatmod.network.core", numbers.coreBlocks());
		graphics.text(this.font, core, 8, 58, ScreenParts.TEXT_COLOR, false);

		List<NetworkMenu.Row> rows = report.rows();
		for (int i = this.scrolled * COLUMNS; i < Math.min(rows.size(), (this.scrolled + ROWS) * COLUMNS); i++) {
			NetworkMenu.Row row = rows.get(i);
			int x = 8 + i % COLUMNS * COLUMN_WIDTH;
			int y = LIST_Y + (i / COLUMNS - this.scrolled) * ROW_HEIGHT;
			graphics.fakeItem(new ItemStack(row.block()), x, y);
			Component count = row.broken() == 0
				? Component.literal("× " + row.count())
				: Component.translatable("gui.bigfatmod.network.broken", row.count(), row.broken());
			graphics.text(this.font, count, x + 20, y + 5, row.broken() == 0 ? ScreenParts.TEXT_COLOR : ScreenParts.WARNING_COLOR, false);
			if (ScreenParts.isOver(mouseX, mouseY, x, y, COLUMN_WIDTH - 2, ROW_HEIGHT - 2)) {
				graphics.setTooltipForNextFrame(this.font, row.block().getName(), graphics.mouseX(), graphics.mouseY());
			}
		}
	}
}
