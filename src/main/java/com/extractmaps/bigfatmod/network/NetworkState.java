package com.extractmaps.bigfatmod.network;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Why a network works or not. */
public enum NetworkState {
	ONLINE,
	NO_POWER,
	/** Too many devices for a network without a core. */
	NEEDS_CORE,
	TWO_CORES,
	CORE_TOO_BIG,
	/** Only for a single device: the cable to it is full. */
	NO_CHANNEL;

	public Component text() {
		return Component.translatable("gui.bigfatmod.network." + this.name().toLowerCase(Locale.ROOT));
	}

	public Component hint() {
		return Component.translatable("gui.bigfatmod.network." + this.name().toLowerCase(Locale.ROOT) + ".hint");
	}
}
