package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.MainframeInfo;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.terminal.Orders;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Every mainframe, and what it is doing. */
public class JobsScreen extends ChildScreen {
	private static final int ROWS = 4;
	private static final int ROW_HEIGHT = 36;
	private static final int LIST_Y = 20;
	private static final int ROW_WIDTH = 176;
	private static final int INTERVAL = 10;
	static final int TIME_COLOR = 0xFF2E7D32;

	private final Scroller scroller = new Scroller(ROWS);
	private final List<Button> cancels = new ArrayList<>();
	private List<MainframeInfo> mainframes = List.of();
	private boolean answered;
	private int untilNext;

	public JobsScreen(PanelScreen<?> parent) {
		super(parent, Component.translatable("gui.bigfatmod.jobs"), 208, LIST_Y + ROWS * ROW_HEIGHT + 30);
	}

	@Override
	protected void init() {
		super.init();
		this.cancels.clear();
		this.scroller.place(this.left + 8 + ROW_WIDTH + 4, this.top + LIST_Y, ROWS * ROW_HEIGHT - 2);
		for (int row = 0; row < ROWS; row++) {
			int place = row;
			this.cancels.add(this.addButton(8 + ROW_WIDTH - 46, LIST_Y + row * ROW_HEIGHT + 19, 44, 14, Component.translatable("gui.cancel"), () -> {
				int index = place + this.scroller.first();
				if (index < this.mainframes.size()) {
					this.ask(Orders.Ask.CANCEL, this.mainframes.get(index).pos());
				}
			}));
		}

		this.addButton(8, this.panelHeight - 24, 76, 18, Component.translatable("gui.back"), this::back);
		this.update();
	}

	private void ask(Orders.Ask ask, BlockPos pos) {
		ClientPlayNetworking.send(new Orders.Order(this.parent.getMenu().containerId, ask, Optional.empty(), 0, pos));
	}

	@Override
	public void tick() {
		super.tick();
		if (--this.untilNext <= 0) {
			this.untilNext = INTERVAL;
			this.ask(Orders.Ask.JOBS, BlockPos.ZERO);
		}
	}

	public void receive(List<MainframeInfo> mainframes) {
		this.mainframes = mainframes;
		this.answered = true;
		this.update();
	}

	private void update() {
		this.scroller.setRows(this.mainframes.size());
		for (int row = 0; row < this.cancels.size(); row++) {
			int index = row + this.scroller.first();
			this.cancels.get(row).setVisible(index < this.mainframes.size() && this.mainframes.get(index).goal().isPresent());
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return this.scroller.click(event) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		boolean dragged = this.scroller.drag(event);
		this.update();
		return dragged || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.scroller.release();
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		this.scroller.scroll(scrollY);
		this.update();
		return true;
	}

	static Component time(int seconds) {
		if (seconds < 0) {
			return Component.translatable("gui.bigfatmod.jobs.starting");
		}

		return seconds < 60 ? Component.translatable("gui.bigfatmod.jobs.seconds", seconds) : Component.translatable("gui.bigfatmod.jobs.minutes", Math.ceilDiv(seconds, 60));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		this.scroller.draw(graphics);
		if (this.answered && this.mainframes.isEmpty()) {
			this.text(graphics, Component.translatable("gui.bigfatmod.plan.no_mainframe"), 10, LIST_Y + 6, ROW_WIDTH, ScreenParts.WARNING_COLOR);
		}

		for (int row = 0; row < Math.min(ROWS, this.mainframes.size() - this.scroller.first()); row++) {
			MainframeInfo info = this.mainframes.get(row + this.scroller.first());
			int y = LIST_Y + row * ROW_HEIGHT;
			graphics.fill(this.left + 8, this.top + y, this.left + 8 + ROW_WIDTH, this.top + y + ROW_HEIGHT - 2, 0xFFD8D8D8);
			if (info.goal().isPresent()) {
				var goal = info.goal().get();
				this.item(graphics, goal, 10, y + 1);
				this.text(graphics, Component.literal(ScreenParts.number(Math.ceilDiv(goal.amount(), Keys.unit(goal.key()))) + " ").append(Keys.name(goal.key())), 30, y + 2, 148, ScreenParts.TEXT_COLOR);
				this.text(graphics, time(info.secondsLeft()), 30, y + 11, TIME_COLOR);
				ScreenParts.drawFill(graphics, this.left + 30, this.top + y + 23, 90, 6, Math.min(info.progress(), 0.74F));
			} else {
				graphics.fakeItem(new ItemStack(ModBlocks.MAINFRAME_UNIT), this.left + 10, this.top + y + 1);
				this.text(graphics, Component.translatable("gui.bigfatmod.jobs.free"), 30, y + 2, ScreenParts.TEXT_COLOR);
				this.text(graphics, Component.translatable("gui.bigfatmod.jobs.size", info.memory() / 1024, info.processors()), 30, y + 11, 148, ScreenParts.TEXT_COLOR);
			}
		}
	}
}
