package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.logistics.LogisticsBlockEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.item.Items;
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

	/** Whether it is one of the buttons beside the panel, with this tooltip. */
	public static boolean isSideButton(Screen screen, Object button, Component tooltip) {
		return screen instanceof PanelScreen<?> panel && panel.sideButtons.stream().anyMatch(side -> side.button == button && side.tooltip.get().equals(tooltip));
	}

	/** Whether a middle click on a ghost slot asks for an amount. */
	protected boolean canSetAmount(int slot) {
		return false;
	}

	protected void send(int what, long number) {
		ClientPlayNetworking.send(new Ghosts.SetNumber(this.menu.containerId, what, number));
	}

	protected void askPriority(long now, int what) {
		this.minecraft.gui.setScreen(
			new AmountScreen(
				this, Component.translatable("gui.bigfatmod.priority.title"), new ItemStack(Items.LADDER), now, -LogisticsBlockEntity.MAX_PRIORITY, LogisticsBlockEntity.MAX_PRIORITY,
				new int[] {1, 5, 10}, Component.translatable("gui.done"), number -> this.send(what, number)
			)
		);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		SlotWidget hovered = event.isMiddleMouse() ? this.getHoveredSlot() : null;
		if (hovered == null || !(hovered.slot() instanceof Ghosts.GhostSlot slot) || !slot.hasItem() || !this.canSetAmount(slot.index)) {
			return super.mouseClicked(event, doubleClick);
		}

		ItemStack shown = slot.getItem();
		this.minecraft.gui.setScreen(
			new AmountScreen(
				this, Component.translatable("gui.bigfatmod.amount"), shown.copyWithCount(1), shown.getCount(), 0, Ghosts.MAX_AMOUNT, new int[] {1, 10, 64},
				Component.translatable("gui.done"), number -> this.send(slot.index, number)
			)
		);
		return true;
	}

	protected void press(int id) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
	}

	/** How many buttons stand to the left of the panel, for what other mods draw there. */
	public int sideButtonsBottom() {
		return this.sideButtons.stream().mapToInt(button -> button.y + BUTTON_SIZE).max().orElse(0);
	}

	/** How far the slots beside the panel reach down, or 0 if there are none. */
	public int sideSlotsBottom() {
		return this.menu.slots.stream().filter(slot -> slot.x >= this.imageWidth).mapToInt(slot -> slot.y + 21).max().orElse(0);
	}

	public int right() {
		return this.leftPos + this.imageWidth;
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
		// Slots for cards stand on a small panel of their own.
		int sideX = 0;
		int sideTop = Integer.MAX_VALUE;
		int sideBottom = 0;
		for (Slot slot : this.menu.slots) {
			if (slot.x >= this.imageWidth) {
				sideX = slot.x;
				sideTop = Math.min(sideTop, slot.y);
				sideBottom = Math.max(sideBottom, slot.y + 16);
			}
		}

		if (sideBottom > 0) {
			ScreenParts.drawPanel(graphics, this.leftPos + sideX - 5, this.topPos + sideTop - 5, 26, sideBottom - sideTop + 10);
		}

		for (Slot slot : this.menu.slots) {
			if (!slot.isActive()) {
				continue;
			}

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
