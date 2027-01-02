package com.extractmaps.bigfatmod.card;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A device whose settings fit on a settings card. */
public interface Configurable {
	/** Settings only go to devices that answer the same. */
	String settingsType();

	void writeSettings(ValueOutput output);

	void readSettings(ValueInput input);

	/** What the player reads after that. */
	default Component pastedText() {
		return Component.translatable("message.bigfatmod.settings_card.pasted");
	}
}
