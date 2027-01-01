package com.extractmaps.bigfatmod.progression;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Gives a player the tip of a step of our Progression tabs when they finish it. */
public record ProgressionTip(String textKey) implements CustomPacketPayload {
	public static final Type<ProgressionTip> TYPE = new Type<>(BigFatMod.id("tip"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ProgressionTip> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, ProgressionTip::textKey, ProgressionTip::new
	);
	private static final List<String> TABS = List.of("power/", "crystals/");
	private static final int CHECK_INTERVAL = 20;
	private static final Map<ServerPlayer, Set<Identifier>> FINISHED = new WeakHashMap<>();

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK_INTERVAL == 0) {
				check(server);
			}
		});
	}

	private static void check(MinecraftServer server) {
		List<AdvancementHolder> steps = server.getAdvancements()
			.getAllAdvancements()
			.stream()
			.filter(step -> step.id().getNamespace().equals(BigFatMod.MOD_ID) && TABS.stream().anyMatch(step.id().getPath()::startsWith))
			.toList();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// What was finished before the player joined is old news.
			boolean joined = !FINISHED.containsKey(player);
			Set<Identifier> finished = FINISHED.computeIfAbsent(player, p -> new HashSet<>());
			for (AdvancementHolder step : steps) {
				boolean isNew = player.getAdvancements().getOrStartProgress(step).isDone() && finished.add(step.id());
				if (isNew && !joined && ServerPlayNetworking.canSend(player, TYPE)) {
					ServerPlayNetworking.send(player, new ProgressionTip("advancements.bigfatmod." + step.id().getPath().replace('/', '.') + ".tip"));
				}
			}
		}
	}

	@Override
	public Type<ProgressionTip> type() {
		return TYPE;
	}
}
