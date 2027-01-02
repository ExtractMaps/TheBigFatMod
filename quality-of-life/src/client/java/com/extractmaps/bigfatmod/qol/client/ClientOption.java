package com.extractmaps.bigfatmod.qol.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** Something a player can choose in the settings screen, and that is kept in the file. */
public interface ClientOption {
	/** In the order of the settings screen. */
	static List<ClientOption> all() {
		List<ClientOption> all = new ArrayList<>(List.of(Setting.values()));
		all.addAll(List.of(Choice.values()));
		all.addAll(List.of(Amount.values()));
		return all;
	}

	String name();

	Setting.Group group();

	String save();

	/** Text that makes no sense is ignored. */
	void load(String saved);

	void reset();

	AbstractWidget createWidget();

	/** Its name in the file. */
	default String key() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	default Component label() {
		return Component.translatable("options.bigfatmod." + this.key());
	}

	default Component description() {
		return Component.translatable("options.bigfatmod." + this.key() + ".description");
	}
}
