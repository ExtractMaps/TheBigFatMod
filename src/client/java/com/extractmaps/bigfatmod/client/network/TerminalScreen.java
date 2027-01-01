package com.extractmaps.bigfatmod.client.network;

import com.mojang.blaze3d.platform.InputConstants;
import com.extractmaps.bigfatmod.client.FluidSprites;
import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import com.extractmaps.bigfatmod.settings.TechnologySettings.Shows;
import com.extractmaps.bigfatmod.settings.TechnologySettings.Sort;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.terminal.TerminalKind;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.CraftingPlan;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.storage.CellFilter;
import com.extractmaps.bigfatmod.terminal.Orders;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Everything that is stored, with a search box. */
public class TerminalScreen extends PanelScreen<TerminalMenu> {
	private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/creative_inventory/scroller");
	private static final Identifier SCROLLER_OFF = Identifier.withDefaultNamespace("container/creative_inventory/scroller_disabled");
	private static final int WIDTH = 194;
	private static final int SCROLL_X = 174;
	private static final int SCROLL_WIDTH = 12;
	private static final int KNOB_HEIGHT = 15;
	private static final int SEARCH_WIDTH = 88;
	private static final int MIN_ROWS = 2;
	/** Everything that is not the list: its top, the player's slots and some room around the screen. */
	private static final int OTHER_HEIGHT = TerminalMenu.LIST_Y + 14 + 82 + 12;

	private static String lastSearch = "";
	/** What the player ordered last, until they take it out. */
	private static final Set<TransferVariant<?>> PINNED = new LinkedHashSet<>();
	private static final int MAX_PINNED = 9;

	static void pin(TransferVariant<?> key) {
		PINNED.remove(key);
		PINNED.add(key);
		if (PINNED.size() > MAX_PINNED) {
			PINNED.remove(PINNED.iterator().next());
		}
	}

	private final List<Button> tabs = new ArrayList<>();

	private record Shown(TransferVariant<?> key, long amount, String name, String id) {
	}

	private @Nullable Button choice;
	private EditBox search;
	private List<Shown> entries = List.of();
	private int revision = -1;
	private int scrolled;
	private boolean scrolling;
	private boolean clickedList;

	public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, menu.height());
		this.inventoryLabelY = menu.listBottom() + menu.kind().extraHeight() + 3;
	}

	/** As many rows as the window has room for, up to what the player chose. */
	public static int rowsOnScreen(TerminalKind kind) {
		int room = Minecraft.getInstance().getWindow().getGuiScaledHeight() - OTHER_HEIGHT - kind.extraHeight();
		return Math.clamp(room / 18, MIN_ROWS, TechnologySettings.maxRows());
	}

	@Override
	public void init() {
		super.init();
		String before = this.search != null ? this.search.getValue() : TechnologySettings.searchKeep() ? lastSearch : "";
		int searchWidth = Math.min(SEARCH_WIDTH, WIDTH - 22 - this.font.width(this.title));
		this.search = new EditBox(this.font, this.leftPos + WIDTH - 8 - searchWidth, this.topPos + 4, searchWidth, 12, Component.translatable("gui.bigfatmod.terminal.search"));
		this.search.setHint(Component.translatable("gui.bigfatmod.terminal.search").withStyle(EditBox.SEARCH_HINT_STYLE));
		this.search.setMaxLength(50);
		this.search.setValue(before);
		this.search.setResponder(text -> {
			lastSearch = text;
			this.scrolled = 0;
			this.sortEntries();
		});
		this.addRenderableWidget(this.search);
		if (TechnologySettings.searchFocus()) {
			this.setInitialFocus(this.search);
		}

		int y = this.menu.kind() == TerminalKind.CHEST ? 30 : 6;
		this.addSideButton(
			y,
			Component.empty(),
			() -> new ItemStack(switch (TechnologySettings.sort()) {
				case NAME -> Items.NAME_TAG;
				case AMOUNT -> Items.CHEST;
				case MOD -> Items.BOOKSHELF;
			}),
			() -> Component.translatable("gui.bigfatmod.terminal.sort." + TechnologySettings.sort().name().toLowerCase(Locale.ROOT)),
			() -> {
				TechnologySettings.setSort(next(Sort.values(), TechnologySettings.sort()));
				this.sortEntries();
			}
		);
		this.addSideButton(
			y + 22,
			Component.empty(),
			() -> new ItemStack(switch (TechnologySettings.shows()) {
				case ALL -> Items.ENDER_EYE;
				case ITEMS -> Items.APPLE;
				case FLUIDS -> Items.WATER_BUCKET;
				case CRAFTABLE -> Items.CRAFTING_TABLE;
			}),
			() -> Component.translatable("gui.bigfatmod.terminal.shows." + TechnologySettings.shows().name().toLowerCase(Locale.ROOT)),
			() -> {
				TechnologySettings.setShows(next(Shows.values(), TechnologySettings.shows()));
				this.sortEntries();
			}
		);
		if (this.menu.kind().isInNetwork()) {
			y += 44;
			this.addSideButton(y, Component.empty(), () -> new ItemStack(ModBlocks.MAINFRAME_MONITOR), () -> Component.translatable("gui.bigfatmod.jobs"), () -> this.minecraft.gui.setScreen(new JobsScreen(this)));
			this.addSideButton(
				y + 22, Component.empty(), () -> new ItemStack(Items.COMPARATOR), () -> Component.translatable("gui.bigfatmod.terminal.settings"),
				() -> this.minecraft.gui.setScreen(new TerminalSettingsScreen(this))
			);
		}

		this.tabs.clear();
		if (this.menu.kind() == TerminalKind.BLUEPRINT) {
			this.addSideButton(y + 44, Component.empty(), () -> new ItemStack(Items.LAVA_BUCKET), () -> Component.translatable("gui.bigfatmod.blueprint.clear"), () -> this.press(TerminalMenu.BUTTON_CLEAR));
			int top = this.topPos + this.menu.listBottom() + 3;
			for (Blueprint.Kind kind : Blueprint.Kind.values()) {
				Button tab = Button.builder(Component.translatable("gui.bigfatmod.blueprint.tab." + kind.getSerializedName()), pressed -> this.press(TerminalMenu.BUTTON_KIND + kind.ordinal()))
					.bounds(this.leftPos + 7 + kind.ordinal() * 45, top, 44, 14)
					.build();
				tab.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.blueprint." + kind.getSerializedName() + ".hint")));
				this.tabs.add(this.addRenderableWidget(tab));
			}

			int desk = this.topPos + this.menu.listBottom() + TerminalMenu.DESK_Y;
			this.addRenderableWidget(
				Button.builder(Component.translatable("gui.bigfatmod.blueprint.write"), pressed -> this.press(TerminalMenu.BUTTON_WRITE))
					.bounds(this.leftPos + TerminalMenu.DESK_PAPER_X - 12, desk + 18, 40, 16)
					.build()
			);
			this.choice = this.addRenderableWidget(
				Button.builder(Component.translatable("gui.bigfatmod.blueprint.next"), pressed -> this.press(TerminalMenu.BUTTON_CHOICE)).bounds(this.leftPos + 30, desk + 38, 60, 16).build()
			);
			this.updateTabs();
		}

		if (this.menu.kind() == TerminalKind.CRAFTING) {
			this.addSideButton(y + 44, Component.empty(), () -> new ItemStack(ModBlocks.DRIVE_BAY), () -> Component.translatable("gui.bigfatmod.terminal.empty_grid"), () -> this.press(0));
		}

		this.sortEntries();
	}

	private static <E extends Enum<E>> E next(E[] values, E now) {
		return values[(now.ordinal() + 1) % values.length];
	}

	private void updateTabs() {
		for (int i = 0; i < this.tabs.size(); i++) {
			this.tabs.get(i).active = this.menu.deskKind().ordinal() != i;
		}

		if (this.choice != null) {
			this.choice.setVisible(this.menu.deskKind() == Blueprint.Kind.STONECUTTING);
		}
	}

	@Override
	protected boolean canSetAmount(int slot) {
		return this.menu.isDeskSlot(slot) && this.menu.deskKind() == Blueprint.Kind.MACHINE;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.updateTabs();
		// Things would jump away from under the mouse while the player is taking a lot of them.
		if (this.revision != this.menu.revision()) {
			if (this.minecraft.hasShiftDown() && !this.entries.isEmpty()) {
				this.updateAmounts();
			} else {
				this.sortEntries();
			}
		}
	}

	private void updateAmounts() {
		this.revision = this.menu.revision();
		this.entries = this.entries.stream().map(entry -> new Shown(entry.key, this.menu.shown().getOrDefault(entry.key, 0L), entry.name, entry.id)).toList();
	}

	private void sortEntries() {
		this.revision = this.menu.revision();
		String[] words = this.search.getValue().toLowerCase(Locale.ROOT).strip().split("\\s+");
		Shows shows = TechnologySettings.shows();
		List<Shown> found = new ArrayList<>();
		CellFilter filter = this.menu.filter();
		Map<TransferVariant<?>, Long> all = new HashMap<>(this.menu.shown());
		this.menu.craftable().forEach(key -> all.putIfAbsent(key, 0L));
		all.forEach((key, amount) -> {
			if (!filter.allows(key, false) || shows == Shows.CRAFTABLE && !this.menu.craftable().contains(key)) {
				return;
			}

			if (shows == Shows.ITEMS && !(key instanceof ItemVariant) || shows == Shows.FLUIDS && !(key instanceof FluidVariant)) {
				return;
			}

			Shown entry = new Shown(key, amount, Keys.name(key).getString().toLowerCase(Locale.ROOT), Keys.id(key).toString());
			for (String word : words) {
				boolean matches = word.startsWith("@") ? entry.id.substring(0, entry.id.indexOf(':')).contains(word.substring(1)) : entry.name.contains(word) || entry.id.contains(word);
				if (!matches) {
					return;
				}
			}

			found.add(entry);
		});
		Comparator<Shown> byName = Comparator.comparing(Shown::name).thenComparing(Shown::id);
		Comparator<Shown> order = switch (TechnologySettings.sort()) {
			case NAME -> byName;
			case AMOUNT -> Comparator.<Shown>comparingLong(entry -> -entry.amount / Keys.unit(entry.key)).thenComparing(byName);
			case MOD -> Comparator.<Shown, String>comparing(entry -> entry.id.substring(0, entry.id.indexOf(':'))).thenComparing(byName);
		};
		found.sort(TechnologySettings.pinOrders() ? Comparator.<Shown, Boolean>comparing(entry -> !PINNED.contains(entry.key)).thenComparing(order) : order);
		this.entries = found;
		this.scrollTo(this.scrolled);
	}

	// Scrolling.

	private int hiddenRows() {
		return Math.max(0, Math.ceilDiv(this.entries.size(), TerminalMenu.COLUMNS) - this.menu.rows());
	}

	private void scrollTo(int row) {
		this.scrolled = Math.clamp(row, 0, this.hiddenRows());
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (!super.mouseScrolled(x, y, scrollX, scrollY)) {
			this.scrollTo(this.scrolled - (int)Math.signum(scrollY));
		}

		return true;
	}

	private void dragScrollbar(double y) {
		double way = this.menu.rows() * 18 - KNOB_HEIGHT;
		this.scrollTo((int)Math.round((y - this.topPos - TerminalMenu.LIST_Y - KNOB_HEIGHT / 2.0) / way * this.hiddenRows()));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.scrolling) {
			this.dragScrollbar(event.y());
			return true;
		}

		return this.clickedList || super.mouseDragged(event, dx, dy);
	}

	// Clicking on the list.

	private boolean isOverList(double x, double y) {
		return ScreenParts.isOver((int)x - this.leftPos, (int)y - this.topPos, TerminalMenu.LIST_X, TerminalMenu.LIST_Y, TerminalMenu.COLUMNS * 18, this.menu.rows() * 18);
	}

	private @Nullable Shown entryAt(double x, double y) {
		if (!this.isOverList(x, y)) {
			return null;
		}

		int column = ((int)x - this.leftPos - TerminalMenu.LIST_X) / 18;
		int row = ((int)y - this.topPos - TerminalMenu.LIST_Y) / 18 + this.scrolled;
		int index = row * TerminalMenu.COLUMNS + column;
		return index < this.entries.size() ? this.entries.get(index) : null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.search.isMouseOver(event.x(), event.y()) && event.isRightMouse()) {
			this.search.setValue("");
			this.setFocused(this.search);
			return true;
		}

		if (event.isLeftMouse() && ScreenParts.isOver((int)event.x() - this.leftPos, (int)event.y() - this.topPos, SCROLL_X, TerminalMenu.LIST_Y, SCROLL_WIDTH, this.menu.rows() * 18)) {
			this.scrolling = true;
			this.dragScrollbar(event.y());
			return true;
		}

		if (!this.isOverList(event.x(), event.y())) {
			return super.mouseClicked(event, doubleClick);
		}

		this.setFocused(null);
		this.clickedList = true;
		Shown entry = this.entryAt(event.x(), event.y());
		if (entry != null && this.menu.craftable().contains(entry.key) && (event.isMiddleMouse() || entry.amount == 0 && this.menu.getCarried().isEmpty())) {
			this.clickedList = false;
			this.askHowMany(entry);
		} else if (event.isLeftMouse() || event.isRightMouse()) {
			if (entry != null && this.menu.getCarried().isEmpty()) {
				PINNED.remove(entry.key);
			}

			TerminalMenu.Action action = event.hasShiftDown() ? TerminalMenu.Action.SHIFT : event.isRightMouse() ? TerminalMenu.Action.RIGHT : TerminalMenu.Action.LEFT;
			ClientPlayNetworking.send(new TerminalMenu.Click(this.menu.containerId, action, Optional.ofNullable(entry).map(Shown::key)));
		}

		return true;
	}

	private void askHowMany(Shown entry) {
		this.minecraft.gui.setScreen(
			new AmountScreen(
				this, Component.translatable("gui.bigfatmod.amount.order"), Ghosts.show(Ghosts.entry(entry.key, 1)), 1, 1, CraftingPlan.MAX_ORDER, new int[] {1, 10, 64},
				Component.translatable("gui.bigfatmod.amount.next"),
				number -> ClientPlayNetworking.send(new Orders.Order(this.menu.containerId, Orders.Ask.PLAN, Optional.of(entry.key), number * Keys.unit(entry.key), BlockPos.ZERO))
			)
		);
	}

	/** The answer to an order. */
	public static void receive(Minecraft minecraft, Orders.Plan plan) {
		if (minecraft.gui.screen() instanceof CraftingPlanScreen screen) {
			screen.receive(plan);
		} else if (minecraft.gui.screen() instanceof TerminalScreen terminal && terminal.menu.containerId == plan.menu()) {
			minecraft.gui.setScreen(new CraftingPlanScreen(terminal, plan));
		}
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.scrolling || this.clickedList) {
			this.scrolling = false;
			this.clickedList = false;
			return true;
		}

		return super.mouseReleased(event);
	}

	/** While the player types, keys such as E must not close the screen. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		return event.key() != InputConstants.KEY_ESCAPE && this.search.canConsumeInput() ? this.search.keyPressed(event) || true : super.keyPressed(event);
	}

	// Drawing.

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos + TerminalMenu.LIST_Y;
		int height = this.menu.rows() * 18;
		for (int i = 0; i < this.menu.rows() * TerminalMenu.COLUMNS; i++) {
			ScreenParts.drawSlot(graphics, x + TerminalMenu.LIST_X + i % TerminalMenu.COLUMNS * 18, y + i / TerminalMenu.COLUMNS * 18, false);
		}

		ScreenParts.drawPower(graphics, x + SCROLL_X, y, SCROLL_WIDTH, height - 2, 0.0F, true);
		int hidden = this.hiddenRows();
		int knob = hidden == 0 ? 0 : (height - 2 - KNOB_HEIGHT) * this.scrolled / hidden;
		graphics.blitSprite(GuiPipeline.TEXTURED, hidden == 0 ? SCROLLER_OFF : SCROLLER, x + SCROLL_X, y + knob, SCROLL_WIDTH, KNOB_HEIGHT);
		if (this.menu.kind() == TerminalKind.CRAFTING) {
			ScreenParts.drawArrow(graphics, x + 86, this.topPos + this.menu.listBottom() + 23, 24, 0.0F);
		} else if (this.menu.kind() == TerminalKind.BLUEPRINT) {
			ScreenParts.drawArrow(graphics, x + 67, this.topPos + this.menu.listBottom() + TerminalMenu.DESK_Y + 19, 24, 0.0F);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		int first = this.scrolled * TerminalMenu.COLUMNS;
		for (int i = first; i < Math.min(this.entries.size(), first + this.menu.rows() * TerminalMenu.COLUMNS); i++) {
			this.drawEntry(graphics, this.entries.get(i), TerminalMenu.LIST_X + i % TerminalMenu.COLUMNS * 18, TerminalMenu.LIST_Y + (i - first) / TerminalMenu.COLUMNS * 18);
		}

		NetworkState state = this.menu.state();
		int middle = TerminalMenu.LIST_X + TerminalMenu.COLUMNS * 9;
		if (state != NetworkState.ONLINE) {
			int y = TerminalMenu.LIST_Y + 18;
			graphics.fill(middle - 70, y - 4, middle + 70, y + 12, 0xFFC6C6C6);
			this.drawProblem(graphics, state.text(), state.hint(), middle, y);
		} else if (this.entries.isEmpty() && this.revision > 0) {
			Component text = Component.translatable("gui.bigfatmod.terminal." + (this.menu.shown().isEmpty() ? "nothing" : "not_found"));
			int half = this.font.width(text) / 2 + 4;
			graphics.fill(middle - half, TerminalMenu.LIST_Y + 18, middle + half, TerminalMenu.LIST_Y + 34, 0xFF8B8B8B);
			this.drawCentered(graphics, text, middle, TerminalMenu.LIST_Y + 22, 0xFFFFFFFF);
		}

		if (this.menu.charge() >= 0) {
			Component charge = Component.translatable("gui.bigfatmod.terminal.charge", this.menu.charge() / 10);
			graphics.text(this.font, charge, WIDTH - 8 - this.font.width(charge), this.inventoryLabelY, this.menu.charge() == 0 ? ScreenParts.WARNING_COLOR : ScreenParts.TEXT_COLOR, false);
		}

		this.drawHovered(graphics);
	}

	private void drawEntry(GuiGraphicsExtractor graphics, Shown entry, int x, int y) {
		if (entry.key instanceof ItemVariant item) {
			graphics.fakeItem(item.toStack(), x, y);
		} else if (entry.key instanceof FluidVariant fluid) {
			graphics.blitSprite(GuiPipeline.TEXTURED, FluidSprites.sprite(fluid.getFluid()), x, y, 16, 16, FluidSprites.color(fluid.getFluid()));
		}

		boolean craftable = this.menu.craftable().contains(entry.key);
		if (craftable && entry.amount > 0) {
			// A plus in the corner of what can also be ordered.
			graphics.fill(x, y + 2, x + 5, y + 3, 0xFF57A639);
			graphics.fill(x + 2, y, x + 3, y + 5, 0xFF57A639);
		}

		ScreenParts.drawAmount(graphics, this.font, entry.amount == 0 && craftable ? Component.translatable("gui.bigfatmod.terminal.craft").getString() : amount(entry), x, y);
	}

	private static String amount(Shown entry) {
		long whole = entry.amount / Keys.unit(entry.key);
		if (entry.key instanceof FluidVariant && whole < 10) {
			return String.format(Locale.ROOT, "%.1f", (double)entry.amount / Keys.unit(entry.key));
		}

		return com.extractmaps.bigfatmod.power.Power.shortNumber(whole);
	}

	private void drawHovered(GuiGraphicsExtractor graphics) {
		Shown entry = this.entryAt(graphics.mouseX(), graphics.mouseY());
		if (entry == null || this.scrolling) {
			return;
		}

		int x = (graphics.mouseX() - this.leftPos - TerminalMenu.LIST_X) / 18 * 18 + TerminalMenu.LIST_X;
		int y = (graphics.mouseY() - this.topPos - TerminalMenu.LIST_Y) / 18 * 18 + TerminalMenu.LIST_Y;
		graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
		if (!this.menu.getCarried().isEmpty()) {
			return;
		}

		List<Component> lines = new ArrayList<>(entry.key instanceof ItemVariant item ? getTooltipFromItem(this.minecraft, item.toStack()) : List.of(Keys.name(entry.key)));
		String text = entry.key instanceof FluidVariant ? String.format(Locale.ROOT, "%,.2f", (double)entry.amount / Keys.unit(entry.key)) : String.format(Locale.ROOT, "%,d", entry.amount);
		lines.add(Component.translatable("gui.bigfatmod.terminal.stored" + (entry.key instanceof FluidVariant ? ".buckets" : ""), text).withStyle(ChatFormatting.GRAY));
		if (this.menu.craftable().contains(entry.key)) {
			lines.add(Component.translatable("gui.bigfatmod.terminal.order" + (entry.amount == 0 ? ".first" : "")).withStyle(ChatFormatting.GREEN));
		}

		graphics.setComponentTooltipForNextFrame(this.font, lines, graphics.mouseX(), graphics.mouseY());
	}
}
