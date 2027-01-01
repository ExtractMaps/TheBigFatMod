package com.extractmaps.bigfatmod.qol.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** For players who have it switched on, one log takes the whole tree with it and one ore the whole vein. */
public final class VeinMining {
	private static final int MOST_BLOCKS = 128;
	/** Five times as tiring as mining the blocks one by one. */
	private static final float EXTRA_EXHAUSTION = 0.02F;
	/** Trees are looked at further than they are cut, because the leaves of a big one are far from the ground. */
	private static final int MOST_SEARCHED = 1024;
	private static final Set<UUID> ON = new HashSet<>();
	private static boolean working;

	private VeinMining() {
	}

	public static void init() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (!working && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer && isOn(serverPlayer)) {
				mine(serverLevel, serverPlayer, pos, state);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> ON.remove(player.getUUID()));
	}

	public static void setOn(ServerPlayer player, boolean on) {
		if (on) {
			ON.add(player.getUUID());
		} else {
			ON.remove(player.getUUID());
		}
	}

	public static boolean isOn(ServerPlayer player) {
		return ON.contains(player.getUUID());
	}

	private static void mine(ServerLevel level, ServerPlayer player, BlockPos start, BlockState mined) {
		if (player.preventsBlockDrops() || player.isSpectator() || player.isShiftKeyDown() || !WorldRules.isOn(level, WorldRules.VEIN_MINING)) {
			return;
		}
		Set<TagKey<Block>> kinds = kinds(mined);
		if (kinds.isEmpty()) {
			return;
		}

		List<BlockPos> blocks = connected(level, start, mined, kinds);
		if (mined.is(BlockTags.LOGS) && !isTree(level, start, blocks)) {
			return;
		}

		working = true;
		try {
			for (BlockPos pos : blocks.subList(0, Math.min(blocks.size(), MOST_BLOCKS - 1))) {
				if (!canGoOn(player, level.getBlockState(pos))) {
					break;
				}
				// This asks for permission and costs durability like any other block.
				if (level.mayInteract(player, pos) && player.gameMode.destroyBlock(pos)) {
					player.causeFoodExhaustion(EXTRA_EXHAUSTION);
				}
			}
		} finally {
			working = false;
		}
	}

	/** Only logs with leaves that grew there are a tree. Otherwise one log would take a whole log house with it. */
	private static boolean isTree(Level level, BlockPos start, List<BlockPos> logs) {
		return hasLeaves(level, start) || logs.stream().anyMatch(pos -> hasLeaves(level, pos));
	}

	private static boolean hasLeaves(Level level, BlockPos log) {
		for (BlockPos near : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
			if (level.isLoaded(near)) {
				BlockState state = level.getBlockState(near);
				if (state.is(BlockTags.LEAVES) && !state.getValueOrElse(BlockStateProperties.PERSISTENT, false) || state.is(BlockTags.WART_BLOCKS)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Stops before the tool breaks or the player gets too hungry to run. The first block has not worn the tool yet, so one more use is kept for it. */
	private static boolean canGoOn(ServerPlayer player, BlockState state) {
		ItemStack tool = player.getMainHandItem();
		boolean rightTool = state.is(BlockTags.LOGS) ? tool.is(ItemTags.AXES) : player.hasCorrectToolForDrops(state);
		return rightTool && (!tool.isDamageableItem() || tool.getDamageValue() < tool.getMaxDamage() - 2) && player.getFoodData().getFoodLevel() > 6;
	}

	/** The tags that say which ore or which wood a block is. Stone and deepslate ores share theirs, and so do logs and wood. */
	private static Set<TagKey<Block>> kinds(BlockState state) {
		return state.typeHolder().tags().filter(VeinMining::isKind).collect(Collectors.toSet());
	}

	private static boolean isKind(TagKey<Block> tag) {
		String path = tag.location().getPath();
		if (tag.location().getNamespace().equals("c")) {
			return path.startsWith("ores/");
		}
		return (path.endsWith("_logs") || path.endsWith("_stems")) && !path.endsWith("natural_logs");
	}

	private static List<BlockPos> connected(Level level, BlockPos start, BlockState mined, Set<TagKey<Block>> kinds) {
		List<BlockPos> found = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>(Set.of(start));
		Queue<BlockPos> next = new ArrayDeque<>(List.of(start));
		while (!next.isEmpty()) {
			BlockPos from = next.remove();
			for (BlockPos near : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
				if (!level.isLoaded(near) || seen.contains(near)) {
					continue;
				}
				BlockState state = level.getBlockState(near);
				if (state.is(mined.getBlock()) || kinds.stream().anyMatch(state::is)) {
					BlockPos pos = near.immutable();
					seen.add(pos);
					found.add(pos);
					next.add(pos);
					if (found.size() == MOST_SEARCHED) {
						return found;
					}
				}
			}
		}
		return found;
	}
}
