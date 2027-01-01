package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A small screen that opens over the one of a block, and goes back to it afterwards. The block's screen stays open for the server. */
public abstract class ChildScreen extends Screen {
	protected final PanelScreen<?> parent;
	protected final int panelWidth;
	protected final int panelHeight;
	protected int left;
	protected int top;

	protected ChildScreen(PanelScreen<?> parent, Component title, int width, int height) {
		super(title);
		this.parent = parent;
		this.panelWidth = width;
		this.panelHeight = height;
	}

	@Override
	protected void init() {
		super.init();
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
	}

	protected Button addButton(int x, int y, int width, int height, Component text, Runnable action) {
		return this.addRenderableWidget(Button.builder(text, pressed -> action.run()).bounds(this.left + x, this.top + y, width, height).build());
	}

	protected void back() {
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public void onClose() {
		this.back();
	}

	/** The block may be gone, or the player too far away. */
	@Override
	public void tick() {
		super.tick();
		if (this.minecraft.player == null || this.minecraft.player.containerMenu != this.parent.getMenu()) {
			this.minecraft.gui.setScreen(null);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		ScreenParts.drawPanel(graphics, this.left, this.top, this.panelWidth, this.panelHeight);
		this.text(graphics, this.title, 8, 6, ScreenParts.TEXT_COLOR);
	}

	/** At a place on the panel. */
	protected void text(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(this.font, text, this.left + x, this.top + y, color, false);
	}

	protected void text(GuiGraphicsExtractor graphics, Component text, int x, int y, int width, int color) {
		graphics.text(this.font, this.font.plainSubstrByWidth(text.getString(), width), this.left + x, this.top + y, color, false);
	}

	protected void item(GuiGraphicsExtractor graphics, Entry entry, int x, int y) {
		graphics.fakeItem(Ghosts.show(entry).copyWithCount(1), this.left + x, this.top + y);
	}
}
