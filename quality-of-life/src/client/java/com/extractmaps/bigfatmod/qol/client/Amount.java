package com.extractmaps.bigfatmod.qol.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;

/** Settings that are a number. */
public enum Amount implements ClientOption {
	MINIMAP_SIZE(Setting.Group.MAP, 60, 160, 10, 90),
	MINIMAP_ZOOM(Setting.Group.MAP, 0.5, 4, 0.5, 1),
	LEAVES_AMOUNT(Setting.Group.VIEW, 50, 400, 50, 100);

	private final Setting.Group group;
	private final double min;
	private final double max;
	private final double step;
	private final double normal;
	private double value;

	Amount(Setting.Group group, double min, double max, double step, double normal) {
		this.group = group;
		this.min = min;
		this.max = max;
		this.step = step;
		this.normal = normal;
		this.value = normal;
	}

	public double value() {
		return this.value;
	}

	@Override
	public Setting.Group group() {
		return this.group;
	}

	@Override
	public String save() {
		return Double.toString(this.value);
	}

	@Override
	public void load(String saved) {
		try {
			double number = Double.parseDouble(saved);
			if (!Double.isNaN(number)) {
				this.value = Math.clamp(number, this.min, this.max);
			}
		} catch (NumberFormatException e) {
			this.reset();
		}
	}

	@Override
	public void reset() {
		this.value = this.normal;
	}

	@Override
	public AbstractWidget createWidget() {
		var slider = new OtherSettings.Slider(this.label(), this.min, this.max, this.step, this.value, value -> ClientSettings.set(this, value.toString()));
		slider.setTooltip(Tooltip.create(this.description()));
		return slider;
	}
}
