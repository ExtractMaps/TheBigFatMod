package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A plain panel with a box around every slot, and buttons on its left. */
public abstract class PanelScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	private static final int BUTTON_SIZE = 20;
	private static final int BUTTON_X = -BUTTON_SIZE - 2;

	private record SideButton(Button button, int y, @Nullable Supplier<ItemStack> icon, Supplier<Component> tooltip) {
	}

	private final List<SideButton> sideButtons = new ArrayList<>();

	protected PanelScreen(T menu, Inventory inventory, Component title, int width, int height) {
		super(menu, inventory, title, width, height);
	}

	@Override
	public void init() {
		this.sideButtons.clear();
		super.init();
	}

	/** @param icon the item on the button. Without one the button shows its text. */
	protected void addSideButton(int y, Component text, @Nullable Supplier<ItemStack> icon, Supplier<Component> tooltip, Runnable action) {
		int width = icon == null ? Math.max(BUTTON_SIZE, this.font.width(text) + 8) : BUTTON_SIZE;
		Button button = Button.builder(icon == null ? text : Component.empty(), pressed -> action.run())
			.bounds(this.leftPos - 2 - width, this.topPos + y, width, BUTTON_SIZE)
			.build();
		this.addRenderableWidget(button);
		this.sideButtons.add(new SideButton(button, y, icon, tooltip));
		button.setTooltip(Tooltip.create(tooltip.get()));
	}

	protected void press(int id) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
	}

	/** How many buttons stand to the left of the panel, for what other mods draw there. */
	public int sideButtonsBottom() {
		return this.sideButtons.stream().mapToInt(button -> button.y + BUTTON_SIZE).max().orElse(0);
	}

	public int left() {
		return this.leftPos;
	}

	public int top() {
		return this.topPos;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		for (SideButton button : this.sideButtons) {
			button.button.setTooltip(Tooltip.create(button.tooltip.get()));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		ScreenParts.drawPanel(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
		for (Slot slot : this.menu.slots) {
			ScreenParts.drawSlot(graphics, this.leftPos + slot.x, this.topPos + slot.y, false);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		for (SideButton button : this.sideButtons) {
			if (button.icon != null) {
				graphics.fakeItem(button.icon.get(), BUTTON_X + 2, button.y + 2);
			}
		}
	}

	protected void drawCentered(GuiGraphicsExtractor graphics, Component text, int centerX, int y, int color) {
		graphics.text(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
	}

	/** A message that explains itself when the mouse is on it. */
	protected void drawProblem(GuiGraphicsExtractor graphics, Component text, Component hint, int centerX, int y) {
		this.drawCentered(graphics, text, centerX, y, ScreenParts.WARNING_COLOR);
		int width = this.font.width(text);
		if (ScreenParts.isOver(graphics.mouseX() - this.leftPos, graphics.mouseY() - this.topPos, centerX - width / 2, y, width, this.font.lineHeight)) {
			graphics.setTooltipForNextFrame(this.font, this.font.split(hint, 180), graphics.mouseX(), graphics.mouseY());
		}
	}
}
