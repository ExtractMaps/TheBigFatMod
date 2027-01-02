package com.extractmaps.bigfatmod.far;

import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;

/** What is behind a {@link FarMenu} on the server. */
public interface FarHost {
	default Container container() {
		return new SimpleContainer(0);
	}

	/** What the screen shows. As many as the kind says. */
	List<LongSupplier> numbers();

	/** Texts that the screen shows. */
	default List<Component> lines() {
		return List.of();
	}

	default void press(ServerPlayer player, int button) {
	}

	/** Something that the player typed. */
	default void write(ServerPlayer player, String text) {
	}

	default void closed(Player player) {
	}

	boolean stillValid(Player player);
}
