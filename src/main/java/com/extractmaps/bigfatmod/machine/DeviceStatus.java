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
	POWER_FULL,
	/** It is night, or something is in the way of the sun. */
	NO_SUN,
	/** Another resonance generator is already part of the group. */
	NOT_ALONE,
	/** Everything in the area is mined. */
	DONE;

	public boolean isProblem() {
		return this == NO_POWER || this == OUTPUT_FULL || this == NO_FUEL || this == NO_STEAM || this == NOT_ALONE;
	}
}
