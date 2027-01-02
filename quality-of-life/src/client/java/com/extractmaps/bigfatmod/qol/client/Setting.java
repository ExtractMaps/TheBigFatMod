package com.extractmaps.bigfatmod.qol.client;

import java.util.Locale;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** Everything a player can switch on and off. */
public enum Setting implements ClientOption {
	TOOLTIPS(Group.ITEMS),
	TOOLTIP_ANIMATIONS(Group.ITEMS),
	DURABILITY(Group.ITEMS),
	CONTAINER_PREVIEW(Group.ITEMS),
	SORT_BUTTONS(Group.ITEMS),
	TIER_SPARKLE(Group.ITEMS),
	VEIN_MINING(Group.MINING),
	LOOK_AT_PANEL(Group.HUD),
	PICKUP_LIST(Group.HUD),
	ARMOR_HUD(Group.HUD),
	EFFECTS_HUD(Group.HUD),
	/** Takes the most room, so it waits for its key. */
	INVENTORY_HUD(Group.HUD, false),
	VILLAGER_NAMES(Group.HUD),
	MINIMAP(Group.MAP),
	MINIMAP_COORDINATES(Group.MAP),
	MINIMAP_BIOME(Group.MAP),
	MINIMAP_TIME(Group.MAP),
	MINIMAP_ANIMALS(Group.MAP),
	MINIMAP_VILLAGERS(Group.MAP),
	MINIMAP_HOSTILE(Group.MAP),
	MINIMAP_CAVES(Group.MAP),
	PLACE_MARKERS(Group.MAP),
	ZOOM(Group.VIEW),
	FREECAM(Group.VIEW),
	FALLING_LEAVES(Group.VIEW),
	SMOOTH_CHAT(Group.MENUS),
	CHAT_LINE(Group.MENUS),
	BIG_ADVANCEMENTS(Group.MENUS),
	FAVOURITE_WORLDS(Group.MENUS);

	/** The headings of the settings screen. */
	public enum Group {
		ITEMS,
		MINING,
		HUD,
		MAP,
		VIEW,
		MENUS;

		public Component label() {
			return Component.translatable("options.bigfatmod.group." + this.name().toLowerCase(Locale.ROOT));
		}
	}

	private final Group group;
	private final boolean normal;
	private boolean on;

	Setting(Group group) {
		this(group, true);
	}

	Setting(Group group, boolean normal) {
		this.group = group;
		this.normal = normal;
		this.on = normal;
	}

	@Override
	public Group group() {
		return this.group;
	}

	public boolean isOn() {
		return this.on;
	}

	@Override
	public String save() {
		return Boolean.toString(this.on);
	}

	@Override
	public void load(String saved) {
		this.on = Boolean.parseBoolean(saved);
	}

	@Override
	public void reset() {
		this.on = this.normal;
	}

	@Override
	public AbstractWidget createWidget() {
		return CycleButton.onOffBuilder(this.on)
			.withTooltip(on -> Tooltip.create(this.description()))
			.create(this.label(), (button, on) -> ClientSettings.set(this, on));
	}
}
