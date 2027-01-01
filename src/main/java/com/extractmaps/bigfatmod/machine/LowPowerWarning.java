package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Tells players near a machine that it has run out of power. Each of them hears this at most once a minute. */
public record LowPowerWarning(Component machine) implements CustomPacketPayload {
	public static final Type<LowPowerWarning> TYPE = new Type<>(BigFatMod.id("low_power"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LowPowerWarning> CODEC = StreamCodec.composite(
		ComponentSerialization.STREAM_CODEC, LowPowerWarning::machine, LowPowerWarning::new
	);
	private static final double DISTANCE = 32.0;
	private static final int TICKS_BETWEEN = 1200;
	private static final Map<ServerPlayer, Integer> LAST_TOLD = new WeakHashMap<>();

	static void send(ServerLevel level, BlockPos pos, Component machine) {
		for (ServerPlayer player : level.players()) {
			Integer last = LAST_TOLD.get(player);
			boolean near = player.position().closerThan(Vec3.atCenterOf(pos), DISTANCE);
			if (near && (last == null || player.tickCount - last >= TICKS_BETWEEN) && ServerPlayNetworking.canSend(player, TYPE)) {
				LAST_TOLD.put(player, player.tickCount);
				ServerPlayNetworking.send(player, new LowPowerWarning(machine));
			}
		}
	}

	@Override
	public Type<LowPowerWarning> type() {
		return TYPE;
	}
}
