package com.extractmaps.bigfatmod.client.network;

import com.mojang.blaze3d.platform.InputConstants;
import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.BlueprintItem;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.terminal.MachineTerminalMenu;
import com.extractmaps.bigfatmod.terminal.MachineTerminalMenu.Line;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The blueprints of every dispatcher, below the machine that it feeds. */
public class MachineTerminalScreen extends PanelScreen<MachineTerminalMenu> {
	private static final int WIDTH = 194;
	private static final int SEARCH_WIDTH = 82;

	/** @param line null for the name of a machine */
	private record Row(ItemStack machine, int count, @Nullable Line line) {
	}

	private final Scroller scroller = new Scroller(MachineTerminalMenu.ROWS);
	private List<Row> rows = List.of();
	private EditBox search;
	private int revision = -1;
	private boolean clickedList;

	public MachineTerminalScreen(MachineTerminalMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, MachineTerminalMenu.INVENTORY_Y + 82);
		this.inventoryLabelY = MachineTerminalMenu.INVENTORY_Y - 11;
	}

	@Override
	public void init() {
		super.init();
		String before = this.search == null ? "" : this.search.getValue();
		this.search = new EditBox(this.font, this.leftPos + WIDTH - 8 - SEARCH_WIDTH, this.topPos + 4, SEARCH_WIDTH, 12, Component.translatable("gui.bigfatmod.terminal.search"));
		this.search.setHint(Component.translatable("gui.bigfatmod.terminal.search").withStyle(EditBox.SEARCH_HINT_STYLE));
		this.search.setValue(before);
		this.search.setResponder(text -> this.update());
		this.addRenderableWidget(this.search);
		this.scroller.place(this.leftPos + 174, this.topPos + MachineTerminalMenu.LIST_Y, MachineTerminalMenu.ROWS * 18 - 2);
		this.update();
	}

	private static boolean matches(Line line, String text) {
		return line.machine().getHoverName().getString().toLowerCase(Locale.ROOT).contains(text) || line.blueprints().stream().anyMatch(stack -> matches(stack, text));
	}

	private static boolean matches(ItemStack stack, String text) {
		Blueprint blueprint = BlueprintItem.read(stack);
		return blueprint != null && Keys.name(blueprint.main().key()).getString().toLowerCase(Locale.ROOT).contains(text);
	}

	private void update() {
		this.revision = this.menu.revision();
		String text = this.search.getValue().toLowerCase(Locale.ROOT).strip();
		Map<String, List<Line>> groups = new TreeMap<>();
		this.menu.lines().stream().filter(line -> matches(line, text)).forEach(line -> groups.computeIfAbsent(line.machine().getHoverName().getString(), name -> new ArrayList<>()).add(line));
		List<Row> rows = new ArrayList<>();
		groups.values().forEach(lines -> {
			rows.add(new Row(lines.getFirst().machine(), lines.size(), null));
			lines.forEach(line -> rows.add(new Row(line.machine(), 1, line)));
		});
		this.rows = rows;
		this.scroller.setRows(rows.size());
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (this.revision != this.menu.revision()) {
			this.update();
		}
	}

	private boolean isOverList(double x, double y) {
		return ScreenParts.isOver((int)x - this.leftPos, (int)y - this.topPos, 8, MachineTerminalMenu.LIST_Y, 9 * 18, MachineTerminalMenu.ROWS * 18);
	}

	private @Nullable Row rowAt(double x, double y) {
		int index = this.isOverList(x, y) ? ((int)y - this.topPos - MachineTerminalMenu.LIST_Y) / 18 + this.scroller.first() : -1;
		return index >= 0 && index < this.rows.size() && this.rows.get(index).line != null ? this.rows.get(index) : null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.scroller.click(event)) {
			return true;
		} else if (!this.isOverList(event.x(), event.y())) {
			return super.mouseClicked(event, doubleClick);
		}

		this.setFocused(null);
		this.clickedList = true;
		Row row = this.rowAt(event.x(), event.y());
		if (row != null) {
			int slot = Math.min(((int)event.x() - this.leftPos - 8) / 18, DispatcherBlockEntity.SLOTS - 1);
			ClientPlayNetworking.send(new MachineTerminalMenu.Swap(this.menu.containerId, row.line.pos(), slot, event.hasShiftDown()));
		}

		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return this.scroller.drag(event) || this.clickedList || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.scroller.release();
		if (this.clickedList) {
			this.clickedList = false;
			return true;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		this.scroller.scroll(scrollY);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return event.key() != InputConstants.KEY_ESCAPE && this.search.canConsumeInput() ? this.search.keyPressed(event) || true : super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		this.scroller.draw(graphics);
		for (int i = 0; i < Math.min(MachineTerminalMenu.ROWS, this.rows.size() - this.scroller.first()); i++) {
			if (this.rows.get(i + this.scroller.first()).line != null) {
				for (int slot = 0; slot < DispatcherBlockEntity.SLOTS; slot++) {
					ScreenParts.drawSlot(graphics, this.leftPos + 8 + slot * 18, this.topPos + MachineTerminalMenu.LIST_Y + i * 18, false);
				}
			}
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		String text = this.search.getValue().toLowerCase(Locale.ROOT).strip();
		if (this.rows.isEmpty() && this.revision > 0) {
			graphics.text(this.font, Component.translatable("gui.bigfatmod.machine_terminal." + (this.menu.lines().isEmpty() ? "nothing" : "not_found")), 10, 24, ScreenParts.TEXT_COLOR, false);
		}

		Row hovered = this.rowAt(graphics.mouseX(), graphics.mouseY());
		for (int i = 0; i < Math.min(MachineTerminalMenu.ROWS, this.rows.size() - this.scroller.first()); i++) {
			Row row = this.rows.get(i + this.scroller.first());
			int y = MachineTerminalMenu.LIST_Y + i * 18;
			if (row.line == null) {
				graphics.fakeItem(row.machine, 8, y);
				Component name = row.count == 1 ? row.machine.getHoverName() : Component.translatable("gui.bigfatmod.machine_terminal.count", row.machine.getHoverName(), row.count);
				graphics.text(this.font, name, 28, y + 5, ScreenParts.TEXT_COLOR, false);
				continue;
			}

			for (int slot = 0; slot < row.line.blueprints().size(); slot++) {
				ItemStack blueprint = row.line.blueprints().get(slot);
				int x = 8 + slot * 18;
				if (!blueprint.isEmpty()) {
					BlueprintLook.draw(graphics, blueprint, x, y);
					if (!text.isEmpty() && matches(blueprint, text)) {
						graphics.fill(x, y, x + 16, y + 16, 0x6057A639);
					}
				}

				if (row == hovered && (graphics.mouseX() - this.leftPos - 8) / 18 == slot) {
					graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
					if (!blueprint.isEmpty() && this.menu.getCarried().isEmpty()) {
						graphics.setComponentTooltipForNextFrame(this.font, getTooltipFromItem(this.minecraft, blueprint), graphics.mouseX(), graphics.mouseY());
					}
				}
			}
		}
	}
}
