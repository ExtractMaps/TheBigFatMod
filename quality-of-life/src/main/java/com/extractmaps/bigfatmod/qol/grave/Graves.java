package com.extractmaps.bigfatmod.qol.grave;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.world.WorldRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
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

	/** The gravestones that still wait for their player. */
	private static final AttachmentType<List<GlobalPos>> WAITING = AttachmentRegistry.create(
		QualityOfLife.id("graves"), builder -> builder.persistent(GlobalPos.CODEC.listOf()).copyOnDeath()
	);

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
			List<GlobalPos> graves = new ArrayList<>(player.getAttachedOrElse(WAITING, List.of()));
			graves.add(GlobalPos.of(level.dimension(), pos.immutable()));
			player.setAttached(WAITING, List.copyOf(graves));
			player.sendSystemMessage(Component.translatable("message.bigfatmod.grave", pos.getX(), pos.getY(), pos.getZ()));
		}
	}

	/** For the map. Those that are gone are forgotten as soon as somebody is near enough to tell. */
	public static List<GlobalPos> of(ServerPlayer player) {
		List<GlobalPos> graves = player.getAttachedOrElse(WAITING, List.of());
		List<GlobalPos> left = graves.stream().filter(grave -> {
			ServerLevel level = player.level().getServer().getLevel(grave.dimension());
			return level != null && (!level.isLoaded(grave.pos()) || level.getBlockEntity(grave.pos()) instanceof GraveBlockEntity entity && entity.belongsTo(player));
		}).toList();
		if (left.size() < graves.size()) {
			player.setAttached(WAITING, left);
		}
		return left;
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
