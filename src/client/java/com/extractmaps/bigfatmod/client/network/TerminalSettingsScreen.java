package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.settings.TechnologySettings;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The settings of the Technology tab that are about terminals, without leaving the terminal. */
public class TerminalSettingsScreen extends ChildScreen {
	private static final int ROW_HEIGHT = 22;

	private final List<Map<String, Object>> settings;

	public TerminalSettingsScreen(PanelScreen<?> parent) {
		this(parent, TechnologySettings.forTerminals());
	}

	private TerminalSettingsScreen(PanelScreen<?> parent, List<Map<String, Object>> settings) {
		super(parent, Component.translatable("gui.bigfatmod.terminal.settings"), 236, 50 + settings.size() * ROW_HEIGHT);
		this.settings = settings;
	}

	@Override
	@SuppressWarnings("unchecked")
	protected void init() {
		super.init();
		for (int i = 0; i < this.settings.size(); i++) {
			Map<String, Object> setting = this.settings.get(i);
			Object now = ((Supplier<Object>)setting.get("get")).get();
			List<Object> options = now instanceof Boolean ? List.of(true, false) : (List<Object>)setting.get("options");
			Component text = now instanceof Boolean on ? Component.translatable(on ? "options.on" : "options.off") : Component.translatable((String)now);
			this.addButton(150, 20 + i * ROW_HEIGHT, 78, 18, text, () -> {
				((Consumer<Object>)setting.get("set")).accept(options.get((options.indexOf(now) + 1) % options.size()));
				this.rebuildWidgets();
			}).setTooltip(Tooltip.create(Component.translatable((String)setting.get("description"))));
		}

		this.addButton(150, this.panelHeight - 25, 78, 18, Component.translatable("gui.done"), this::back);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		for (int i = 0; i < this.settings.size(); i++) {
			this.text(graphics, Component.translatable((String)this.settings.get(i).get("label")), 8, 25 + i * ROW_HEIGHT, 140, ScreenParts.TEXT_COLOR);
		}
	}
}
