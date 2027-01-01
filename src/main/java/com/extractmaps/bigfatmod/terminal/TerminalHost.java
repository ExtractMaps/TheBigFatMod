package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.crafting.Crafting;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.storage.Stock;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What a terminal looks into. */
public interface TerminalHost {
	/** Null while there is nothing to show. May be another one after every call. */
	@Nullable Stock stock();

	NetworkState state();

	/** Uses power for moving something once. */
	boolean pay();

	boolean stillValid(Player player);

	/** What the network can make, or null. */
	default @Nullable Crafting crafting() {
		return null;
	}

	/** From 0 to 1000 for a terminal that runs on its own charge, or -1. */
	default int charge() {
		return -1;
	}
}
