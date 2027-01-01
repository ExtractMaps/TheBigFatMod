package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity.Use;
import com.extractmaps.bigfatmod.crafting.MainframeInfo;
import com.extractmaps.bigfatmod.crafting.MainframeMenu;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.storage.Keys;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MainframeScreen extends PanelScreen<MainframeMenu> {
	private Button use;
	private Button cancel;

	public MainframeScreen(MainframeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 128);
		// It has no slots of the player.
		this.inventoryLabelY = 10_000;
	}

	@Override
	public void init() {
		super.init();
		this.use = this.addRenderableWidget(
			Button.builder(Component.empty(), pressed -> this.press(MainframeMenu.BUTTON_USE)).bounds(this.leftPos + 84, this.topPos + 46, 84, 16).build()
		);
		this.cancel = this.addRenderableWidget(
			Button.builder(Component.translatable("gui.bigfatmod.mainframe.cancel"), pressed -> this.press(MainframeMenu.BUTTON_CANCEL)).bounds(this.leftPos + 84, this.topPos + 104, 84, 16).build()
		);
		this.update();
	}

	private void update() {
		MainframeInfo info = this.menu.info();
		this.use.setVisible(info != null);
		this.cancel.setVisible(info != null && info.goal().isPresent());
		if (info != null) {
			this.use.setMessage(Component.translatable("gui.bigfatmod.mainframe.use." + Use.values()[info.use()].name().toLowerCase(Locale.ROOT)));
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.update();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		MainframeInfo info = this.menu.info();
		if (info == null) {
			return;
		}

		ScreenParts.drawIcon(graphics, ModBlocks.MAINFRAME_PROCESSOR, 22, 18);
		graphics.text(this.font, Component.translatable("gui.bigfatmod.mainframe.memory", info.memory() / 1024), 40, 20, ScreenParts.TEXT_COLOR, false);
		graphics.text(this.font, Component.translatable("gui.bigfatmod.mainframe.processors", info.processors()), 40, 31, ScreenParts.TEXT_COLOR, false);
		graphics.text(this.font, Component.translatable("gui.bigfatmod.mainframe.use"), 8, 50, ScreenParts.TEXT_COLOR, false);
		graphics.fill(8, 68, 168, 90, 0xFFD8D8D8);
		if (info.goal().isEmpty()) {
			graphics.text(this.font, Component.translatable("gui.bigfatmod.mainframe.free"), 14, 75, ScreenParts.TEXT_COLOR, false);
			return;
		}

		var goal = info.goal().get();
		graphics.fakeItem(Ghosts.show(goal).copyWithCount(1), 11, 71);
		Component making = Component.translatable("gui.bigfatmod.mainframe.making", ScreenParts.number(Ghosts.units(goal)), Keys.name(goal.key()));
		graphics.text(this.font, this.font.plainSubstrByWidth(making.getString(), 134), 31, 70, ScreenParts.TEXT_COLOR, false);
		Component time = JobsScreen.time(info.secondsLeft());
		graphics.text(this.font, Component.translatable("gui.bigfatmod.mainframe.steps", info.sent(), info.total(), time), 31, 80, JobsScreen.TIME_COLOR, false);
		ScreenParts.drawFill(graphics, 9, 94, 158, 6, Math.min(info.progress(), 0.74F));
	}
}
