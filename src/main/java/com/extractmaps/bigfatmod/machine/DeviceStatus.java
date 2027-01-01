package com.extractmaps.bigfatmod.machine;

/** What a device is doing. Each has a text, gui.bigfatmod.status.(name). */
public enum DeviceStatus {
	IDLE,
	WORKING,
	NO_POWER,
	OUTPUT_FULL,
	/** A redstone signal, or the lack of one, keeps it off. */
	OFF,
	NO_FUEL,
	NO_STEAM,
	POWER_FULL;

	public boolean isProblem() {
		return this == NO_POWER || this == OUTPUT_FULL || this == NO_FUEL || this == NO_STEAM;
	}
}
