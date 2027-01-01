package com.extractmaps.bigfatmod.card;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A device whose settings fit on a settings card. */
public interface Configurable {
	/** Settings only go to devices that answer the same. */
	String settingsType();

	void writeSettings(ValueOutput output);

	void readSettings(ValueInput input);
}
