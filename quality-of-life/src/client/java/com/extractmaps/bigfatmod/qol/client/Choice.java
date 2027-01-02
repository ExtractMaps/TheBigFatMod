package com.extractmaps.bigfatmod.qol.client;

import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** Settings with a few fixed values. The first one is the normal one. */
public enum Choice implements ClientOption {
	DURABILITY_STYLE(Setting.Group.ITEMS, "both", "bar", "numbers"),
	MINIMAP_SHAPE(Setting.Group.MAP, "square", "round"),
	MINIMAP_TURNING(Setting.Group.MAP, "north", "player");

	private final Setting.Group group;
	private final List<String> values;
	private String value;

	Choice(Setting.Group group, String... values) {
		this.group = group;
		this.values = List.of(values);
		this.value = values[0];
	}

	public String value() {
		return this.value;
	}

	public boolean is(String value) {
		return this.value.equals(value);
	}

	@Override
	public Setting.Group group() {
		return this.group;
	}

	@Override
	public String save() {
		return this.value;
	}

	@Override
	public void load(String saved) {
		if (this.values.contains(saved)) {
			this.value = saved;
		}
	}

	@Override
	public void reset() {
		this.value = this.values.getFirst();
	}

	@Override
	public AbstractWidget createWidget() {
		return CycleButton.<String>builder(value -> Component.translatable("options.bigfatmod." + this.key() + "." + value), this.value)
			.withValues(this.values)
			.withTooltip(value -> Tooltip.create(this.description()))
			.create(this.label(), (button, value) -> ClientSettings.set(this, value));
	}
}
