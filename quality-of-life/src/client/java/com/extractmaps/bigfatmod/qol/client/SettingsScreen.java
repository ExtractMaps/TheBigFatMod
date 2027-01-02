package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.hud.MovePartsScreen;
import com.extractmaps.bigfatmod.qol.client.hud.Small;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** All settings of The Big Fat Mod: a search box and the categories on the left, and the settings of one category on the right. Mod Menu opens it. */
public class SettingsScreen extends Screen {
	public static final Component TITLE = Component.translatable("options.bigfatmod.title");
	public static final String GENERAL = "general";
	private static final int TOP = 24;
	private static final int BOTTOM = 32;
	private static final int CONTROL_WIDTH = 90;
	private static final int GRAY = 0xFFA0A0A0;
	/** The categories with a picture of their own. */
	private static final Set<String> ICONS = Set.of("items", "mining", "hud", "map", "view", "menus", "machines", "terminals", "help");

	/** One setting: its name and what it does on the left, and its button on the right. */
	record Option(Component label, Component description, AbstractWidget control) {
		boolean matches(String search) {
			return contains(this.label, search) || contains(this.description, search);
		}
	}

	/** @param section the part of the mod it belongs to, such as "general" or "technology" */
	record Category(String section, String key, Component title, List<Option> options) {
		Identifier icon() {
			String name = this.key.substring(this.key.lastIndexOf('.') + 1);
			return QualityOfLife.id("settings/" + (ICONS.contains(name) ? name : "other"));
		}

		@Nullable
		Component summary() {
			return Language.getInstance().has(this.key + ".summary") ? Component.translatable(this.key + ".summary") : null;
		}
	}

	private final Screen lastScreen;
	private final String section;
	private final List<Category> categories = new ArrayList<>();
	/** These two are kept when the window changes its size, which makes everything again. */
	@Nullable
	private String selected;
	private String search = "";
	private EditBox box;
	private CategoryList categoryList;
	private OptionList optionList;

	public SettingsScreen(Screen lastScreen) {
		this(lastScreen, GENERAL);
	}

	/** @param section whose first category is open at the start */
	public SettingsScreen(Screen lastScreen, String section) {
		super(TITLE);
		this.lastScreen = lastScreen;
		this.section = section;
	}

	@Override
	protected void init() {
		this.categories.clear();
		for (Setting.Group group : Setting.Group.values()) {
			List<Option> options = new ArrayList<>();
			ClientOption.all().stream().filter(option -> option.group() == group).map(option -> new Option(option.label(), option.description(), option.createWidget())).forEach(options::add);
			if (group == Setting.Group.HUD && this.minecraft.level != null) {
				Button move = Button.builder(Component.translatable("options.bigfatmod.move_parts.open"), button -> this.minecraft.gui.setScreen(new MovePartsScreen(this))).build();
				options.add(new Option(Component.translatable("options.bigfatmod.move_parts"), Component.translatable("options.bigfatmod.move_parts.description"), move));
			}
			this.categories.add(new Category(GENERAL, group.key(), group.label(), options));
		}
		this.categories.addAll(OtherSettings.create());
		Category open = this.categories.stream()
			.filter(category -> category.key.equals(this.selected))
			.findFirst()
			.or(() -> this.categories.stream().filter(category -> category.section.equals(this.section)).findFirst())
			.orElse(this.categories.getFirst());

		int left = Math.clamp(this.width / 4, 132, 190);
		this.box = new EditBox(this.font, 6, TOP, left - 6, 18, Component.translatable("options.bigfatmod.search"));
		this.box.setHint(Component.translatable("options.bigfatmod.search").withStyle(EditBox.SEARCH_HINT_STYLE));
		this.box.setValue(this.search);
		this.box.setResponder(text -> {
			this.search = text;
			this.showOptions();
		});
		this.addRenderableWidget(this.box);
		int listTop = TOP + 22;
		this.categoryList = this.addRenderableWidget(new CategoryList(left - 6, this.height - BOTTOM - listTop, 6, listTop));
		this.optionList = this.addRenderableWidget(new OptionList(this.width - left - 10, this.height - BOTTOM - TOP, left + 4, TOP));
		this.categoryList.fill(open);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 75, this.height - 26, 150, 20).build());
	}

	private void open(Category category) {
		this.selected = category.key;
		this.showOptions();
	}

	/** The open category, or while searching everything that fits, from all of them. */
	private void showOptions() {
		if (this.optionList == null) {
			return;
		}
		String search = this.search.strip().toLowerCase(Locale.ROOT);
		this.optionList.clear();
		for (Category category : this.categories) {
			List<Option> options = search.isEmpty()
				? category.key.equals(this.selected) ? category.options : List.of()
				: contains(category.title, search) ? category.options : category.options.stream().filter(option -> option.matches(search)).toList();
			if (!options.isEmpty()) {
				this.optionList.add(category.title, options);
			}
		}
	}

	private static boolean contains(Component text, String search) {
		return text.getString().toLowerCase(Locale.ROOT).contains(search);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(this.font, this.title, this.width / 2, 9, Small.WHITE);
		if (this.optionList.children().isEmpty()) {
			graphics.centeredText(this.font, Component.translatable("options.bigfatmod.search.nothing"), this.optionList.getX() + this.optionList.getWidth() / 2, TOP + 20, GRAY);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.lastScreen);
	}

	private class CategoryList extends ObjectSelectionList<CategoryList.Row> {
		CategoryList(int width, int height, int x, int y) {
			super(SettingsScreen.this.minecraft, width, height, y, 24);
			this.setX(x);
		}

		void fill(Category open) {
			boolean sections = SettingsScreen.this.categories.stream().map(Category::section).distinct().count() > 1;
			String before = "";
			Row chosen = null;
			for (Category category : SettingsScreen.this.categories) {
				if (sections && !category.section.equals(before)) {
					this.addEntry(new Row(null, Component.translatable("options.bigfatmod.tab." + category.section)), before.isEmpty() ? 12 : 18);
					before = category.section;
				}
				Row row = new Row(category, category.title);
				this.addEntry(row, category.summary() == null ? 18 : 24);
				if (category == open) {
					chosen = row;
				}
			}
			super.setSelected(chosen);
			SettingsScreen.this.open(open);
		}

		/** Choosing a category ends a search. The names of the sections are not for choosing. */
		@Override
		public void setSelected(@Nullable Row row) {
			if (row != null && row.category != null) {
				super.setSelected(row);
				SettingsScreen.this.box.setValue("");
				SettingsScreen.this.open(row.category);
			}
		}

		@Override
		@Nullable
		protected Row nextEntry(ScreenDirection direction, Predicate<Row> canSelect, @Nullable Row start) {
			return super.nextEntry(direction, row -> row.category != null && canSelect.test(row), start);
		}

		@Override
		protected void extractSelection(GuiGraphicsExtractor graphics, Row row, int color) {
			if (row.category != null) {
				super.extractSelection(graphics, row, color);
			}
		}

		@Override
		public int getRowWidth() {
			return this.width - 10;
		}

		@Override
		public int getRowLeft() {
			return this.getX() + 2;
		}

		@Override
		protected int scrollBarX() {
			return this.getRight() - this.scrollbarWidth();
		}

		private class Row extends ObjectSelectionList.Entry<Row> {
			@Nullable
			private final Category category;
			private final Component title;

			Row(@Nullable Category category, Component title) {
				this.category = category;
				this.title = title;
			}

			@Override
			public Component getNarration() {
				return this.title;
			}

			@Override
			public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
				return this.category != null && super.mouseClicked(event, doubleClick);
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
				var font = SettingsScreen.this.font;
				if (this.category == null) {
					Small.text(graphics, font, this.title, this.getX() + 4, this.getY() + this.getHeight() - 9, GRAY, 0);
					return;
				}
				graphics.blitSprite(GuiPipeline.TEXTURED, this.category.icon(), this.getX() + 5, this.getY() + (this.getHeight() - 11) / 2, 11, 11);
				Component summary = this.category.summary();
				graphics.text(font, this.title, this.getX() + 21, this.getY() + (summary == null ? 5 : 4), Small.WHITE);
				if (summary != null) {
					Small.text(graphics, font, summary, this.getX() + 21, this.getY() + 14, GRAY, 0);
				}
			}
		}
	}

	private class OptionList extends ContainerObjectSelectionList<OptionList.Row> {
		OptionList(int width, int height, int x, int y) {
			super(SettingsScreen.this.minecraft, width, height, y, 30);
			this.setX(x);
			this.centerListVertically = false;
		}

		void clear() {
			this.clearEntries();
			this.setFocused(null);
			this.setScrollAmount(0);
		}

		void add(Component title, List<Option> options) {
			this.addEntry(new Heading(title), this.children().isEmpty() ? 16 : 26);
			for (Option option : options) {
				OptionRow row = new OptionRow(option, SettingsScreen.this.font.split(option.description, this.getRowWidth() - CONTROL_WIDTH - 16), option != options.getLast());
				this.addEntry(row, Math.max(28, 20 + 9 * row.description.size()));
			}
		}

		@Override
		public int getRowWidth() {
			return this.width - 18;
		}

		@Override
		public int getRowLeft() {
			return this.getX() + 6;
		}

		@Override
		protected int scrollBarX() {
			return this.getRight() - this.scrollbarWidth();
		}

		private abstract class Row extends ContainerObjectSelectionList.Entry<Row> {
		}

		private class Heading extends Row {
			private final Component title;

			Heading(Component title) {
				this.title = title.copy().withStyle(ChatFormatting.UNDERLINE);
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
				graphics.text(SettingsScreen.this.font, this.title, this.getX(), this.getY() + this.getHeight() - 12, Small.WHITE);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of();
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of();
			}
		}

		private class OptionRow extends Row {
			private final Option option;
			private final List<FormattedCharSequence> description;
			private final boolean line;

			OptionRow(Option option, List<FormattedCharSequence> description, boolean line) {
				this.option = option;
				this.description = description;
				this.line = line;
				option.control.setSize(CONTROL_WIDTH, 20);
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
				var font = SettingsScreen.this.font;
				graphics.text(font, this.option.label, this.getX(), this.getY() + 5, Small.WHITE);
				for (int i = 0; i < this.description.size(); i++) {
					graphics.text(font, this.description.get(i), this.getX(), this.getY() + 16 + 9 * i, GRAY);
				}
				this.option.control.setPosition(this.getX() + this.getWidth() - CONTROL_WIDTH, this.getY() + (this.getHeight() - 20) / 2);
				this.option.control.extractRenderState(graphics);
				if (this.line) {
					graphics.fill(this.getX(), this.getY() + this.getHeight() - 1, this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0x30FFFFFF);
				}
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(this.option.control);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(this.option.control);
			}
		}
	}

	/** Without Mod Menu there is no list of mods, so then a gear button in the pause menu and in the options opens the settings. */
	static void addButtons() {
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			return;
		}
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PauseScreen) {
				addButton(screen, "menu.options");
			} else if (screen instanceof OptionsScreen) {
				addButton(screen, "gui.done");
			}
		});
	}

	/** Puts the gear to the left of the button with the given text. */
	private static void addButton(Screen screen, String beside) {
		List<AbstractWidget> widgets = Screens.getWidgets(screen);
		widgets.stream().filter(widget -> widget.getMessage().equals(Component.translatable(beside))).findFirst().ifPresent(widget -> {
			IconButton button = new IconButton(20, "settings", TITLE, () -> Minecraft.getInstance().gui.setScreen(new SettingsScreen(screen)));
			button.setPosition(widget.getX() - 24, widget.getY());
			widgets.add(button);
		});
	}
}
