package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.network.Scroller;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The manual: pages on the left, the open one on the right. Its words are those of the wiki, see tools/guide.py. */
public class GuideScreen extends Screen {
	private static final int ROW = 18;
	private static final int LINE = 10;
	private static final int LIST_WIDTH = 148;
	private static final int LIST_Y = 40;
	private static final int TEXT_Y = 30;
	private static final int HEADING_COLOR = 0xFF2F5FA8;
	private static final int PICKED_COLOR = 0xFFDFE8F6;

	/** @param parts a kind (h for a heading, p for text, i for an item of a list) and the words of each */
	private record Page(String id, String name, ItemStack icon, List<String[]> parts) {
		private boolean matches(String text) {
			return this.name.toLowerCase(Locale.ROOT).contains(text);
		}
	}

	private record Line(FormattedCharSequence text, int color, int x) {
	}

	private static @Nullable String lastPage;

	private final List<Page> pages = new ArrayList<>();
	private List<Page> shown = List.of();
	private Page page;
	private List<Line> lines = List.of();
	private Scroller listScroller = new Scroller(1);
	private Scroller textScroller = new Scroller(1);
	private @Nullable EditBox search;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;

	public GuideScreen(@Nullable String id) {
		super(Component.translatable("gui.bigfatmod.guide"));
		this.load();
		String wanted = id == null ? lastPage : id;
		this.page = this.pages.stream().filter(page -> page.id.equals(wanted)).findFirst().orElse(this.pages.getFirst());
	}

	public static void open(@Nullable String id) {
		Minecraft.getInstance().gui.setScreen(new GuideScreen(id));
	}

	private void load() {
		try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(BigFatMod.id("guide.json"))) {
			for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
				JsonObject json = element.getAsJsonObject();
				String id = json.get("id").getAsString();
				ItemStack icon = BuiltInRegistries.ITEM.getOptional(BigFatMod.id(json.get("icon").getAsString())).map(ItemStack::new).orElse(ItemStack.EMPTY);
				String name = json.has("name") ? json.get("name").getAsString() : icon.getHoverName().getString();
				List<String[]> parts = new ArrayList<>();
				for (JsonElement part : json.getAsJsonArray("parts")) {
					JsonArray pair = part.getAsJsonArray();
					parts.add(new String[] {pair.get(0).getAsString(), pair.get(1).getAsString()});
				}
				if (!icon.isEmpty()) {
					this.pages.add(new Page(id, name, icon, parts));
				}
			}
		} catch (IOException e) {
			throw new IllegalStateException("The guide is missing", e);
		}
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(380, this.width - 16);
		this.panelHeight = Math.min(232, this.height - 16);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		String text = this.search == null ? "" : this.search.getValue();
		this.search = this.addRenderableWidget(new EditBox(this.font, this.left + 8, this.top + 20, LIST_WIDTH, 16, Component.translatable("gui.bigfatmod.guide.search")));
		this.search.setHint(Component.translatable("gui.bigfatmod.guide.search"));
		this.search.setValue(text);
		this.search.setResponder(typed -> this.updateList());

		this.listScroller = new Scroller(this.rows());
		this.listScroller.place(this.left + 8 + LIST_WIDTH - Scroller.WIDTH, this.top + LIST_Y, this.rows() * ROW);
		this.textScroller = new Scroller(this.textRows());
		this.textScroller.place(this.left + this.panelWidth - 8 - Scroller.WIDTH, this.top + TEXT_Y, this.textRows() * LINE);
		this.updateList();
		this.show(this.page);
		int index = this.shown.indexOf(this.page);
		for (int i = this.rows() / 2; i < index; i++) {
			this.listScroller.scroll(-1);
		}
	}

	private int rows() {
		return (this.panelHeight - LIST_Y - 8) / ROW;
	}

	private int textRows() {
		return (this.panelHeight - TEXT_Y - 8) / LINE;
	}

	private int textX() {
		return this.left + LIST_WIDTH + 18;
	}

	private void updateList() {
		String text = this.search.getValue().toLowerCase(Locale.ROOT).strip();
		this.shown = this.pages.stream().filter(page -> page.matches(text)).toList();
		this.listScroller.setRows(this.shown.size());
	}

	private void show(Page page) {
		this.page = page;
		lastPage = page.id;
		int width = this.left + this.panelWidth - 12 - Scroller.WIDTH - this.textX();
		List<Line> lines = new ArrayList<>();
		for (String[] part : page.parts) {
			boolean heading = part[0].equals("h");
			boolean item = part[0].equals("i");
			if (!lines.isEmpty() && !item) {
				lines.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
			}
			boolean first = true;
			for (FormattedCharSequence line : this.font.split(Component.literal(part[1]), width - (item ? 8 : 0))) {
				if (item && first) {
					lines.add(new Line(Component.literal("• ").append("").getVisualOrderText(), ScreenParts.TEXT_COLOR, -1));
				}
				lines.add(new Line(line, heading ? HEADING_COLOR : ScreenParts.TEXT_COLOR, item ? 8 : 0));
				first = false;
			}
		}
		this.lines = merge(lines);
		this.textScroller = new Scroller(this.textRows());
		this.textScroller.place(this.left + this.panelWidth - 8 - Scroller.WIDTH, this.top + TEXT_Y, this.textRows() * LINE);
		this.textScroller.setRows(this.lines.size());
	}

	/** The dot of a list goes on the same line as the words after it. */
	private static List<Line> merge(List<Line> lines) {
		List<Line> merged = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			Line line = lines.get(i);
			merged.add(line.x >= 0 ? line : new Line(FormattedCharSequence.composite(line.text, lines.get(++i).text), line.color, 0));
		}
		return merged;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.listScroller.click(event) || this.textScroller.click(event)) {
			return true;
		}
		int row = ((int)event.y() - this.top - LIST_Y) / ROW;
		if (ScreenParts.isOver((int)event.x(), (int)event.y(), this.left + 8, this.top + LIST_Y, LIST_WIDTH - Scroller.WIDTH - 2, this.rows() * ROW)
			&& this.listScroller.first() + row < this.shown.size()) {
			this.show(this.shown.get(this.listScroller.first() + row));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double x, double y) {
		return this.listScroller.drag(event) || this.textScroller.drag(event) || super.mouseDragged(event, x, y);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.listScroller.release();
		this.textScroller.release();
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (x < this.textX() - 4) {
			this.listScroller.scroll(scrollY);
		} else {
			for (int i = 0; i < 3; i++) {
				this.textScroller.scroll(scrollY);
			}
		}
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		ScreenParts.drawPanel(graphics, this.left, this.top, this.panelWidth, this.panelHeight);
		graphics.text(this.font, this.title, this.left + 8, this.top + 7, ScreenParts.TEXT_COLOR, false);
		for (int i = 0; i < Math.min(this.rows(), this.shown.size() - this.listScroller.first()); i++) {
			Page each = this.shown.get(this.listScroller.first() + i);
			int y = this.top + LIST_Y + i * ROW;
			if (each == this.page) {
				graphics.fill(this.left + 8, y, this.left + 6 + LIST_WIDTH - Scroller.WIDTH, y + ROW, PICKED_COLOR);
			}
			graphics.fakeItem(each.icon, this.left + 9, y + 1);
			String name = this.font.plainSubstrByWidth(each.name, LIST_WIDTH - Scroller.WIDTH - 24);
			graphics.text(this.font, name, this.left + 28, y + 5, ScreenParts.TEXT_COLOR, false);
		}
		this.listScroller.draw(graphics);

		int x = this.textX();
		graphics.fakeItem(this.page.icon, x, this.top + 8);
		graphics.text(this.font, this.page.name, x + 20, this.top + 12, ScreenParts.TEXT_COLOR, false);
		for (int i = 0; i < Math.min(this.textRows(), this.lines.size() - this.textScroller.first()); i++) {
			Line line = this.lines.get(this.textScroller.first() + i);
			graphics.text(this.font, line.text, x + line.x, this.top + TEXT_Y + i * LINE, line.color, false);
		}
		if (this.lines.size() > this.textRows()) {
			this.textScroller.draw(graphics);
		}
	}
}
