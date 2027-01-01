package com.extractmaps.bigfatmod.machine;

/** When a device may work. */
public enum RedstoneMode {
	ALWAYS,
	WITH_SIGNAL,
	WITHOUT_SIGNAL;

	public boolean allows(boolean signal) {
		return this == ALWAYS || signal == (this == WITH_SIGNAL);
	}

	public RedstoneMode next() {
		return values()[(this.ordinal() + 1) % values().length];
	}
}
