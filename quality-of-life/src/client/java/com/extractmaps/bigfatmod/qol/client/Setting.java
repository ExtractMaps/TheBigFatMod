package com.extractmaps.bigfatmod.qol.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Everything a player can switch off. */
public enum Setting {
	TOOLTIPS(Group.ITEMS),
	TOOLTIP_ANIMATIONS(Group.ITEMS),
	CONTAINER_PREVIEW(Group.ITEMS),
	SORT_BUTTONS(Group.ITEMS),
	PICKUP_LIST(Group.ITEMS),
	TIER_SPARKLE(Group.ITEMS),
	VEIN_MINING(Group.MINING),
	LOOK_AT_PANEL(Group.VIEW),
	ZOOM(Group.VIEW),
	FREECAM(Group.VIEW),
	FALLING_LEAVES(Group.VIEW),
	SMOOTH_CHAT(Group.MENUS),
	BIG_ADVANCEMENTS(Group.MENUS),
	FAVOURITE_WORLDS(Group.MENUS);

	/** The headings of the settings screen. */
	public enum Group {
		ITEMS,
		MINING,
		VIEW,
		MENUS;

		public Component label() {
			return Component.translatable("options.bigfatmod.group." + this.name().toLowerCase(Locale.ROOT));
		}
	}

	private final Group group;
	private boolean on = true;

	Setting(Group group) {
		this.group = group;
	}

	public Group group() {
		return this.group;
	}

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
