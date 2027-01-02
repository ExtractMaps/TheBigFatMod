package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.network.CableBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Which cables drone docks look after. A cable that a player takes away on purpose is forgotten, so that nobody has to fight a drone. */
public final class RepairMemory {
	private static final Map<ServerLevel, Map<BlockPos, BlockState>> ALL = new WeakHashMap<>();

	private RepairMemory() {
	}

	public static void init() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (level instanceof ServerLevel serverLevel && state.getBlock() instanceof CableBlock) {
				forget(serverLevel, pos);
			}
		});
	}

	public static void forget(ServerLevel level, BlockPos pos) {
		cables(level).remove(pos);
	}

	static Map<BlockPos, BlockState> cables(ServerLevel level) {
		return ALL.computeIfAbsent(level, key -> new HashMap<>());
	}
}
