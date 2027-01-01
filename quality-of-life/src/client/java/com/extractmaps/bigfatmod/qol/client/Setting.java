package com.extractmaps.bigfatmod.qol.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Everything a player can switch off. */
public enum Setting {
	TOOLTIPS,
	TOOLTIP_ANIMATIONS,
	CONTAINER_PREVIEW,
	LOOK_AT_PANEL,
	PICKUP_LIST,
	TIER_GLOW,
	SORT_BUTTONS;

	private boolean on = true;

	public boolean isOn() {
		return this.on;
	}

	void set(boolean on) {
		this.on = on;
	}

	/** Its name in the file. */
	String key() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Component label() {
		return Component.translatable("options.bigfatmod." + this.key());
	}

	public Component description() {
		return Component.translatable("options.bigfatmod." + this.key() + ".description");
	}
}
