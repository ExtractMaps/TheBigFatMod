package com.extractmaps.bigfatmod.qol.map;

import com.extractmaps.bigfatmod.qol.grave.Graves;
import com.extractmaps.bigfatmod.qol.waystone.Waystones;
import com.extractmaps.bigfatmod.qol.world.WorldRules;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Tells every player about their waystones and graves, whenever something about them has changed. */
public final class MapSync {
	private static final int EVERY = 20;
	/** By connection, because that stays the same after a death, and a new one knows nothing yet. */
	private static final Map<Object, MapMarks> SENT = new WeakHashMap<>();

	private MapSync() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!ServerPlayNetworking.canSend(player, MapMarks.TYPE)) {
					continue;
				}
				MapMarks marks = marks(player);
				if (!marks.equals(SENT.get(player.connection))) {
					SENT.put(player.connection, marks);
					ServerPlayNetworking.send(player, marks);
				}
			}
		});
	}

	public static MapMarks marks(ServerPlayer player) {
		return new MapMarks(Waystones.found(player), Graves.of(player), WorldRules.isOn(player.level(), WorldRules.MONSTERS_ON_MAP));
	}
}
