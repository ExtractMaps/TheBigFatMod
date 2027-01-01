package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crafting.Crafting;
import com.extractmaps.bigfatmod.crafting.CraftingPlan;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
import com.extractmaps.bigfatmod.crafting.MainframeMenu;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.extractmaps.bigfatmod.storage.Keys;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What players and terminals say to each other about crafting. */
public final class Orders {
	/** Longer trees are cut off on the screen. */
	private static final int MAX_LINES = 600;

	private Orders() {
	}

	/** Everything there is a blueprint for. */
	public record Craftable(int menu, List<TransferVariant<?>> keys) implements CustomPacketPayload {
		public static final Type<Craftable> TYPE = new Type<>(BigFatMod.id("craftable"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Craftable> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Craftable::menu, Keys.STREAM_CODEC.apply(ByteBufCodecs.list()), Craftable::keys, Craftable::new
		);

		@Override
		public Type<Craftable> type() {
			return TYPE;
		}
	}

	public enum Ask {
		PLAN,
		START,
		JOBS,
		CANCEL
	}

	/** @param pos of the mainframe to cancel */
	public record Order(int menu, Ask ask, Optional<TransferVariant<?>> key, long amount, BlockPos pos) implements CustomPacketPayload {
		public static final Type<Order> TYPE = new Type<>(BigFatMod.id("order"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Order::menu,
			ByteBufCodecs.VAR_INT.map(i -> Ask.values()[Math.floorMod(i, Ask.values().length)], Ask::ordinal), Order::ask,
			ByteBufCodecs.optional(Keys.STREAM_CODEC), Order::key,
			ByteBufCodecs.VAR_LONG, Order::amount,
			BlockPos.STREAM_CODEC, Order::pos,
			Order::new
		);

		@Override
		public Type<Order> type() {
			return TYPE;
		}
	}

	/** Whether the plan can start. */
	public enum Answer {
		READY,
		STARTED,
		MISSING,
		TOO_LONG,
		NO_MAINFRAME,
		TOO_LITTLE_MEMORY,
		BUSY
	}

	public record Plan(int menu, Answer answer, Entry goal, long size, long crafts, List<CraftingPlan.Node> tree) implements CustomPacketPayload {
		public static final Type<Plan> TYPE = new Type<>(BigFatMod.id("crafting_plan"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Plan> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Plan::menu,
			ByteBufCodecs.VAR_INT.map(i -> Answer.values()[Math.floorMod(i, Answer.values().length)], Answer::ordinal), Plan::answer,
			Entry.STREAM_CODEC, Plan::goal,
			ByteBufCodecs.VAR_LONG, Plan::size,
			ByteBufCodecs.VAR_LONG, Plan::crafts,
			CraftingPlan.Node.STREAM_CODEC.apply(ByteBufCodecs.list()), Plan::tree,
			Plan::new
		);

		@Override
		public Type<Plan> type() {
			return TYPE;
		}
	}

	static void handle(Order order, Crafting crafting, ServerPlayer player) {
		switch (order.ask) {
			case PLAN, START -> {
				TransferVariant<?> key = order.key.orElse(null);
				if (key == null || order.amount <= 0 || !crafting.craftable().contains(key)) {
					return;
				}

				// Worked out again before the start, because things may have changed since the player looked at it.
				CraftingPlan plan = crafting.plan(key, order.amount);
				Answer answer = answer(crafting, plan);
				if (order.ask == Ask.START && answer == Answer.READY && crafting.start(plan, player)) {
					answer = Answer.STARTED;
				}

				List<CraftingPlan.Node> tree = plan.tree();
				ServerPlayNetworking.send(
					player, new Plan(order.menu, answer, plan.goal(), plan.size(), plan.crafts(), List.copyOf(tree.subList(0, Math.min(tree.size(), MAX_LINES))))
				);
			}
			case JOBS -> sendJobs(order.menu, crafting, player);
			case CANCEL -> {
				crafting.mainframes().stream().filter(mainframe -> mainframe.getBlockPos().equals(order.pos)).forEach(MainframeBlockEntity::cancel);
				sendJobs(order.menu, crafting, player);
			}
		}
	}

	private static void sendJobs(int menu, Crafting crafting, ServerPlayer player) {
		ServerPlayNetworking.send(player, new MainframeMenu.Jobs(menu, crafting.mainframes().stream().map(MainframeBlockEntity::info).toList()));
	}

	private static Answer answer(Crafting crafting, CraftingPlan plan) {
		List<MainframeBlockEntity> mainframes = crafting.mainframes().stream().filter(mainframe -> mainframe.use().allows(true)).toList();
		if (plan.isTooLong()) {
			return Answer.TOO_LONG;
		} else if (!plan.isComplete()) {
			return Answer.MISSING;
		} else if (mainframes.isEmpty()) {
			return Answer.NO_MAINFRAME;
		} else if (mainframes.stream().allMatch(mainframe -> mainframe.memory() < plan.size())) {
			return Answer.TOO_LITTLE_MEMORY;
		}

		return crafting.free(plan, true) == null ? Answer.BUSY : Answer.READY;
	}
}
