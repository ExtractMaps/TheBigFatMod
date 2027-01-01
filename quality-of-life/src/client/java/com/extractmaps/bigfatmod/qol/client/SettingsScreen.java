package com.extractmaps.bigfatmod.qol.client;

import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

/** One switch for every feature. A gear button in the pause menu and in the options opens it. */
public class SettingsScreen extends OptionsSubScreen {
	public static final Component TITLE = Component.translatable("options.bigfatmod.title");

	public SettingsScreen(Screen lastScreen) {
		super(lastScreen, Minecraft.getInstance().options, TITLE);
	}

	@Override
	protected void addOptions() {
		for (Setting.Group group : Setting.Group.values()) {
			this.list.addHeader(group.label());
			this.list.addSmall(Arrays.stream(Setting.values()).filter(setting -> setting.group() == group).map(SettingsScreen::createSwitch).toList());
		}
	}

	private static AbstractWidget createSwitch(Setting setting) {
		return CycleButton.onOffBuilder(setting.isOn())
			.withTooltip(on -> Tooltip.create(setting.description()))
			.create(setting.label(), (button, on) -> ClientSettings.set(setting, on));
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
