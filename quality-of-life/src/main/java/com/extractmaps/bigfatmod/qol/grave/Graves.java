package com.extractmaps.bigfatmod.qol.grave;

import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.world.WorldRules;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** Puts a gravestone where a player died. */
public final class Graves {
	private static final int REACH = 6;
	/** Where each player last stood, for deaths in the void or in lava. */
	private static final Map<ServerPlayer, GlobalPos> LAST_GROUND = new WeakHashMap<>();

	private Graves() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.onGround() && !player.isInLava() && player.isAlive()) {
					LAST_GROUND.put(player, GlobalPos.of(player.level().dimension(), player.blockPosition()));
				}
			}
		});
	}

	/** Called when the items of a dead player would fall to the ground. What stays in the inventory still does. */
	public static void bury(ServerPlayer player, ServerLevel level) {
		if (!WorldRules.isOn(level, WorldRules.GRAVESTONES) || player.getInventory().isEmpty() && TrinketContainer.of(player).isEmpty()) {
			return;
		}
		BlockPos pos = findPlace(level, start(player, level));
		if (pos == null) {
			return;
		}

		BlockState grave = QolBlocks.GRAVESTONE
			.defaultBlockState()
			.setValue(GravestoneBlock.FACING, player.getDirection().getOpposite())
			.setValue(GravestoneBlock.FILLED, true)
			.setValue(GravestoneBlock.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
		level.setBlock(pos, grave, Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof GraveBlockEntity entity) {
			List<ItemStackWithSlot> items = GraveBlockEntity.takeAll(player);
			entity.fill(player, items);
			player.sendSystemMessage(Component.translatable("message.bigfatmod.grave", pos.getX(), pos.getY(), pos.getZ()));
		}
	}

	private static BlockPos start(ServerPlayer player, ServerLevel level) {
		BlockPos died = player.blockPosition();
		GlobalPos ground = LAST_GROUND.get(player);
		boolean unreachable = died.getY() < level.getMinY() || level.getFluidState(died).is(FluidTags.LAVA);
		if (unreachable && ground != null && ground.dimension() == level.dimension()) {
			died = ground.pos();
		}
		return died.atY(Math.clamp(died.getY(), level.getMinY(), level.getMaxY()));
	}

	/** The closest place that is free, or only has grass, water or the like. */
	@Nullable
	private static BlockPos findPlace(ServerLevel level, BlockPos start) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(start, REACH, REACH, REACH)) {
			BlockState state = level.getBlockState(pos);
			if (level.isInWorldBounds(pos) && state.canBeReplaced() && !state.hasBlockEntity() && !state.getFluidState().is(FluidTags.LAVA)) {
				return pos.immutable();
			}
		}
		return null;
	}
}
