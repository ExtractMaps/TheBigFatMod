package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** A scrollbar for a list with rows of the same height. */
public class Scroller {
	private static final Identifier KNOB = Identifier.withDefaultNamespace("container/creative_inventory/scroller");
	private static final Identifier KNOB_OFF = Identifier.withDefaultNamespace("container/creative_inventory/scroller_disabled");
	public static final int WIDTH = 12;
	private static final int KNOB_HEIGHT = 15;

	private final int shownRows;
	private int x;
	private int y;
	private int height;
	private int rows;
	private int first;
	private boolean dragged;

	public Scroller(int shownRows) {
		this.shownRows = shownRows;
	}

	public void place(int x, int y, int height) {
		this.x = x;
		this.y = y;
		this.height = height;
	}

	public void setRows(int rows) {
		this.rows = rows;
		this.scrollTo(this.first);
	}

	/** The first row that can be seen. */
	public int first() {
		return this.first;
	}

	private int hidden() {
		return Math.max(0, this.rows - this.shownRows);
	}

	private void scrollTo(int row) {
		this.first = Math.clamp(row, 0, this.hidden());
	}

	public void scroll(double amount) {
		this.scrollTo(this.first - (int)Math.signum(amount));
	}

	public boolean click(MouseButtonEvent event) {
		this.dragged = event.isLeftMouse() && ScreenParts.isOver((int)event.x(), (int)event.y(), this.x, this.y, WIDTH, this.height);
		return this.drag(event);
	}

	public boolean drag(MouseButtonEvent event) {
		if (this.dragged) {
			this.scrollTo((int)Math.round((event.y() - this.y - KNOB_HEIGHT / 2.0) / (this.height - KNOB_HEIGHT) * this.hidden()));
		}

		return this.dragged;
	}

	public void release() {
		this.dragged = false;
	}

	public void draw(GuiGraphicsExtractor graphics) {
		ScreenParts.drawPower(graphics, this.x, this.y, WIDTH, this.height, 0.0F, true);
		int hidden = this.hidden();
		int knob = hidden == 0 ? 0 : (this.height - KNOB_HEIGHT) * this.first / hidden;
		graphics.blitSprite(GuiPipeline.TEXTURED, hidden == 0 ? KNOB_OFF : KNOB, this.x, this.y + knob, WIDTH, KNOB_HEIGHT);
	}
}
