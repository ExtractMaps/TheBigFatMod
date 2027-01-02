package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.hud.MovePartsScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** One switch for every feature, and a tab for each other part of The Big Fat Mod. A gear button in the pause menu and in the options opens it. */
public class SettingsScreen extends OptionsSubScreen {
	public static final Component TITLE = Component.translatable("options.bigfatmod.title");

	private final TabManager tabs = new TabManager(this::addRenderableWidget, this::removeWidget, tab -> this.remember(), tab -> {});
	@Nullable
	private MenuTabBar bar;
	/** Kept when the window changes its size, which makes all tabs again. */
	private int selected;

	public SettingsScreen(Screen lastScreen) {
		super(lastScreen, Minecraft.getInstance().options, TITLE);
	}

	/** The tabs take the place of the title. */
	@Override
	protected void addTitle() {
	}

	@Override
	protected void addContents() {
		MenuTabBar.Builder builder = MenuTabBar.builder(this.tabs, this.width);
		OptionsList general = new OptionsList(this.minecraft, this.width, this);
		for (Setting.Group group : Setting.Group.values()) {
			general.addHeader(group.label());
			List<AbstractWidget> widgets = new ArrayList<>();
			ClientOption.all().stream().filter(option -> option.group() == group).map(ClientOption::createWidget).forEach(widgets::add);
			if (group == Setting.Group.HUD && this.minecraft.level != null) {
				widgets.add(
					Button.builder(Component.translatable("options.bigfatmod.move_parts"), button -> this.minecraft.gui.setScreen(new MovePartsScreen(this)))
						.tooltip(Tooltip.create(Component.translatable("options.bigfatmod.move_parts.description")))
						.build()
				);
			}
			general.addSmall(widgets);
		}
		builder.addTab(tabTitle("general"), new ListTab(general));

		Map<String, Map<String, List<AbstractWidget>>> others = OtherSettings.create();
		if (FabricLoader.getInstance().isModLoaded(QualityOfLife.NAMESPACE)) {
			others.putIfAbsent("technology", Map.of());
		}
		others.forEach((tab, groups) -> {
			OptionsList list = new OptionsList(this.minecraft, this.width, this);
			groups.forEach((group, buttons) -> {
				list.addHeader(Component.translatable(group));
				list.addSmall(buttons);
			});
			if (groups.isEmpty()) {
				list.addHeader(Component.translatable("options.bigfatmod.tab.empty"));
			}
			builder.addTab(tabTitle(tab), new ListTab(list));
		});
		this.bar = this.addRenderableWidget(builder.build());
		this.bar.selectTab(this.selected, false);
	}

	/** Every tab makes its own list. */
	@Override
	protected void addOptions() {
	}

	private void remember() {
		if (this.bar != null && this.bar.getTabs().contains(this.tabs.getCurrentTab())) {
			this.selected = this.bar.getTabs().indexOf(this.tabs.getCurrentTab());
		}
	}

	private static Component tabTitle(String tab) {
		return Component.translatable("options.bigfatmod.tab." + tab);
	}

	@Override
	protected void repositionElements() {
		if (this.bar != null) {
			this.bar.arrangeElements(this.width);
			int top = this.bar.getRectangle().bottom();
			this.layout.setHeaderHeight(top);
			this.layout.arrangeElements();
			this.tabs.setTabArea(new ScreenRectangle(0, top, this.width, this.height - this.layout.getFooterHeight() - top));
		}
	}

	/** Control and a number or Tab changes the tab. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		return this.bar != null && this.bar.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
		graphics.blit(GuiPipeline.TEXTURED, CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0, 0, this.width, this.layout.getHeaderHeight(), 16, 16);
		this.extractMenuBackground(graphics, 0, this.layout.getHeaderHeight(), this.width, this.height);
	}

	/** A tab that is filled by one list. */
	private static class ListTab extends GridLayoutTab {
		private final OptionsList list;

		ListTab(OptionsList list) {
			this.list = list;
		}

		@Override
		public void visitChildren(Consumer<AbstractWidget> consumer) {
			consumer.accept(this.list);
		}

		@Override
		public void doLayout(ScreenRectangle area) {
			this.list.updateSizeAndPosition(area.width(), area.height(), area.top());
		}
	}

	static void addButtons() {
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
