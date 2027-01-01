package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.CraftingPlan.Node;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.terminal.Orders;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** How something will be made, as a tree. A click on a line folds everything below it. */
public class CraftingPlanScreen extends ChildScreen {
	private static final int ROWS = 8;
	private static final int ROW_HEIGHT = 18;
	private static final int LIST_Y = 20;
	private static final int LIST_WIDTH = 216;
	private static final int INDENT = 9;
	private static final int MAX_INDENT = 8;
	private static final int STORED_COLOR = 0xFF2E7D32;
	private static final int CRAFT_COLOR = 0xFF2F62B8;

	private Orders.Plan plan;
	private final Set<Integer> folded = new HashSet<>();
	private final Scroller scroller = new Scroller(ROWS);
	private List<Integer> lines = List.of();
	private Button start;

	public CraftingPlanScreen(PanelScreen<?> parent, Orders.Plan plan) {
		super(parent, Component.translatable("gui.bigfatmod.plan", units(plan.goal()), Keys.name(plan.goal().key())), 248, LIST_Y + ROWS * ROW_HEIGHT + 54);
		this.plan = plan;
	}

	private static String units(com.extractmaps.bigfatmod.storage.CellContents.Entry entry) {
		return units(entry, entry.amount());
	}

	private static String units(com.extractmaps.bigfatmod.storage.CellContents.Entry entry, long amount) {
		return ScreenParts.number(Math.ceilDiv(amount, Keys.unit(entry.key())));
	}

	@Override
	protected void init() {
		super.init();
		this.scroller.place(this.left + 8 + LIST_WIDTH + 4, this.top + LIST_Y, ROWS * ROW_HEIGHT);
		this.addButton(8, this.panelHeight - 26, 76, 18, Component.translatable("gui.back"), this::back);
		this.start = this.addButton(this.panelWidth - 84, this.panelHeight - 26, 76, 18, Component.translatable("gui.bigfatmod.plan.start"), () -> this.ask(Orders.Ask.START));
		this.addButton(this.panelWidth - 166, this.panelHeight - 26, 76, 18, Component.translatable("gui.bigfatmod.plan.again"), () -> this.ask(Orders.Ask.PLAN));
		this.update();
	}

	private void ask(Orders.Ask ask) {
		ClientPlayNetworking.send(new Orders.Order(this.plan.menu(), ask, Optional.of(this.plan.goal().key()), this.plan.goal().amount(), BlockPos.ZERO));
	}

	public void receive(Orders.Plan plan) {
		if (plan.answer() == Orders.Answer.STARTED) {
			TerminalScreen.pin(plan.goal().key());
			this.back();
			if (TechnologySettings.closeAfterOrder()) {
				this.minecraft.player.closeContainer();
			}

			return;
		}

		this.plan = plan;
		this.update();
	}

	private void update() {
		this.start.active = this.plan.answer() == Orders.Answer.READY;
		List<Integer> shown = new ArrayList<>();
		int hiddenBelow = Integer.MAX_VALUE;
		for (int i = 0; i < this.plan.tree().size(); i++) {
			int depth = this.plan.tree().get(i).depth();
			if (depth > hiddenBelow) {
				continue;
			}

			hiddenBelow = this.folded.contains(i) ? depth : Integer.MAX_VALUE;
			shown.add(i);
		}

		this.lines = shown;
		this.scroller.setRows(shown.size());
	}

	private boolean hasChildren(int index) {
		List<Node> tree = this.plan.tree();
		return index + 1 < tree.size() && tree.get(index + 1).depth() > tree.get(index).depth();
	}

	private int lineAt(double x, double y) {
		int row = (int)Math.floor((y - this.top - LIST_Y) / ROW_HEIGHT);
		boolean inside = row >= 0 && row < ROWS && x >= this.left + 8 && x < this.left + 8 + LIST_WIDTH;
		int line = row + this.scroller.first();
		return inside && line < this.lines.size() ? this.lines.get(line) : -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int line = this.lineAt(event.x(), event.y());
		if (this.scroller.click(event)) {
			return true;
		} else if (line >= 0 && this.hasChildren(line)) {
			if (!this.folded.remove(line)) {
				this.folded.add(line);
			}

			this.update();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return this.scroller.drag(event) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.scroller.release();
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		this.scroller.scroll(scrollY);
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		ScreenParts.drawPower(graphics, this.left + 8, this.top + LIST_Y, LIST_WIDTH, ROWS * ROW_HEIGHT, 0.0F, true);
		super.extractRenderState(graphics);
		this.scroller.draw(graphics);
		int hovered = this.lineAt(graphics.mouseX(), graphics.mouseY());
		for (int row = 0; row < Math.min(ROWS, this.lines.size() - this.scroller.first()); row++) {
			int index = this.lines.get(row + this.scroller.first());
			this.drawLine(graphics, index, LIST_Y + row * ROW_HEIGHT, index == hovered);
		}

		int y = LIST_Y + ROWS * ROW_HEIGHT + 5;
		Orders.Answer answer = this.plan.answer();
		this.text(
			graphics, Component.translatable("gui.bigfatmod.plan." + answer.name().toLowerCase(java.util.Locale.ROOT)), 8, y,
			answer == Orders.Answer.READY ? STORED_COLOR : ScreenParts.WARNING_COLOR
		);
		this.text(graphics, Component.translatable("gui.bigfatmod.plan.size", ScreenParts.number(this.plan.crafts()), ScreenParts.number(this.plan.size())), 8, y + 10, ScreenParts.TEXT_COLOR);
	}

	private void drawLine(GuiGraphicsExtractor graphics, int index, int y, boolean hovered) {
		Node node = this.plan.tree().get(index);
		int x = 10 + Math.min(node.depth(), MAX_INDENT) * INDENT;
		graphics.fill(this.left + 8, this.top + y, this.left + 8 + LIST_WIDTH, this.top + y + ROW_HEIGHT - 1, node.missing() > 0 ? 0xFFE0B4B4 : hovered ? 0xFFE4E8EE : 0xFFD2D2D2);
		if (node.depth() > 0) {
			graphics.fill(this.left + x - 6, this.top + y, this.left + x - 5, this.top + y + 9, 0xFF8B8B8B);
			graphics.fill(this.left + x - 6, this.top + y + 8, this.left + x - 1, this.top + y + 9, 0xFF8B8B8B);
		}

		this.item(graphics, node.what(), x, y);
		MutableComponent parts = Component.empty();
		int color = ScreenParts.TEXT_COLOR;
		if (node.missing() > 0) {
			parts = Component.translatable("gui.bigfatmod.plan.node.missing", units(node.what(), node.missing()));
			color = ScreenParts.WARNING_COLOR;
		} else if (node.crafted() > 0) {
			parts = Component.translatable("gui.bigfatmod.plan.node.crafted", units(node.what(), node.crafted()));
			color = CRAFT_COLOR;
		} else if (node.stored() > 0) {
			parts = Component.translatable("gui.bigfatmod.plan.node.stored");
			color = STORED_COLOR;
		}

		int width = this.font.width(parts);
		int end = 8 + LIST_WIDTH - 3;
		this.text(graphics, parts, end - width, y + 5, color);
		MutableComponent name = Component.literal(units(node.what()) + " ").append(Keys.name(node.what().key()));
		this.text(graphics, name, x + 19, y + 5, end - width - x - 24, ScreenParts.TEXT_COLOR);
		if (!hovered) {
			return;
		}

		List<Component> tip = new ArrayList<>(List.of(name));
		if (node.stored() > 0) {
			tip.add(Component.translatable("gui.bigfatmod.plan.tip.stored", units(node.what(), node.stored())).withStyle(ChatFormatting.GREEN));
		}

		if (node.crafted() > 0) {
			tip.add(Component.translatable("gui.bigfatmod.plan.tip.crafted", units(node.what(), node.crafted())).withStyle(ChatFormatting.AQUA));
		}

		if (node.missing() > 0) {
			tip.add(Component.translatable("gui.bigfatmod.plan.tip.missing", units(node.what(), node.missing())).withStyle(ChatFormatting.RED));
		}

		if (this.hasChildren(index)) {
			tip.add(Component.translatable("gui.bigfatmod.plan.tip." + (this.folded.contains(index) ? "unfold" : "fold")).withStyle(ChatFormatting.GRAY));
		}

		graphics.setComponentTooltipForNextFrame(this.font, tip, graphics.mouseX(), graphics.mouseY());
	}
}
