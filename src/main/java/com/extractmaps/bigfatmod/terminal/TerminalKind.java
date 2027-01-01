package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.registry.ModMenus;
import net.minecraft.world.inventory.MenuType;

/** Everything that shows a list of stored items. */
public enum TerminalKind {
	TERMINAL,
	CRAFTING,
	/** Writes blueprints. */
	BLUEPRINT,
	/** One cell, which has a slot on the screen. */
	CHEST,
	PORTABLE;

	public MenuType<TerminalMenu> menu() {
		return ModMenus.TERMINALS.get(this);
	}

	/** How high everything between the list and the player's own slots is. */
	public int extraHeight() {
		return this == CRAFTING ? 62 : this == BLUEPRINT ? 80 : 0;
	}

	/** Whether it belongs to a network, and not to a single cell. */
	public boolean isInNetwork() {
		return this == TERMINAL || this == CRAFTING || this == BLUEPRINT;
	}
}
