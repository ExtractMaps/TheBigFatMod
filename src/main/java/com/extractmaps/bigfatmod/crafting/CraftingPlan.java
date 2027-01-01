package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Works out how to make something, without touching anything. */
public final class CraftingPlan {
	/** A plan with more parts than this takes too long to work out. */
	private static final int MAX_NODES = 5000;
	private static final int MAX_DEPTH = 48;
	/** Nobody orders more than this at once, and the numbers stay far from their limit. */
	public static final long MAX_ORDER = 1_000_000;

	/**
	 * One line of the tree, which is written from top to bottom.
	 *
	 * @param depth how far to the right it is
	 */
	public record Node(Entry what, int depth, long stored, long crafted, long missing) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Node> STREAM_CODEC = StreamCodec.composite(
			Entry.STREAM_CODEC, Node::what,
			ByteBufCodecs.VAR_INT, Node::depth,
			ByteBufCodecs.VAR_LONG, Node::stored,
			ByteBufCodecs.VAR_LONG, Node::crafted,
			ByteBufCodecs.VAR_LONG, Node::missing,
			Node::new
		);
	}

	/** Everything that can still change while it is being worked out. */
	private static class State {
		private final Map<TransferVariant<?>, Long> left = new HashMap<>();
		private final Map<Blueprint, Long> rounds = new LinkedHashMap<>();
		private final List<Node> nodes = new ArrayList<>();
		private long missing;

		private State copy() {
			State copy = new State();
			copy.become(this);
			return copy;
		}

		private void become(State other) {
			this.left.clear();
			this.left.putAll(other.left);
			this.rounds.clear();
			this.rounds.putAll(other.rounds);
			this.nodes.clear();
			this.nodes.addAll(other.nodes);
			this.missing = other.missing;
		}
	}

	private final Entry goal;
	private final Stock stock;
	private final Function<TransferVariant<?>, List<Blueprint>> recipes;
	private final Set<TransferVariant<?>> path = new HashSet<>();
	private State state = new State();
	private int visited;
	private Map<TransferVariant<?>, Long> taken = Map.of();

	private CraftingPlan(Entry goal, Stock stock, Function<TransferVariant<?>, List<Blueprint>> recipes) {
		this.goal = goal;
		this.stock = stock;
		this.recipes = recipes;
	}

	public static CraftingPlan make(Entry goal, Stock stock, Function<TransferVariant<?>, List<Blueprint>> recipes) {
		CraftingPlan plan = new CraftingPlan(goal, stock, recipes);
		plan.need(goal.key(), goal.amount(), 0);
		plan.taken = plan.countTaken();
		return plan;
	}

	private void need(TransferVariant<?> key, long amount, int depth) {
		this.visited++;
		// Whoever orders something wants more of it, so what is there already does not count.
		long spare = depth == 0 ? 0 : this.state.left.computeIfAbsent(key, this.stock::amount);
		long stored = Math.min(spare, amount);
		if (stored > 0) {
			this.state.left.put(key, spare - stored);
		}

		long rest = amount - stored;
		int line = this.state.nodes.size();
		this.state.nodes.add(new Node(new Entry(key, amount), depth, stored, 0, rest));
		List<Blueprint> options = rest == 0 || this.path.contains(key) || depth >= MAX_DEPTH || this.isTooLong() ? List.of() : this.recipes.apply(key);
		if (options.isEmpty()) {
			this.state.missing += rest == 0 ? 0 : 1;
			return;
		}

		this.path.add(key);
		State before = options.size() > 1 ? this.state.copy() : null;
		State first = null;
		for (Blueprint blueprint : options) {
			long missing = this.state.missing;
			this.craft(blueprint, key, rest, depth);
			this.state.nodes.set(line, new Node(new Entry(key, amount), depth, stored, rest, 0));
			if (this.state.missing == missing || before == null) {
				first = null;
				break;
			}

			// Something is missing for this one, so the next one gets a try.
			first = first == null ? this.state : first;
			this.state = before.copy();
		}

		if (first != null) {
			this.state = first;
		}

		this.path.remove(key);
	}

	private void craft(Blueprint blueprint, TransferVariant<?> key, long amount, int depth) {
		Map<TransferVariant<?>, Long> gives = blueprint.gives();
		long rounds = Math.ceilDiv(amount, gives.get(key));
		blueprint.needs().forEach((input, each) -> {
			// What comes back can be used again in the next round.
			long back = Math.min(each, gives.getOrDefault(input, 0L));
			this.need(input, each * rounds - back * (rounds - 1), depth + 1);
		});
		this.state.rounds.merge(blueprint, rounds, Long::sum);
		gives.forEach((output, each) -> {
			long back = Math.min(each, blueprint.needs().getOrDefault(output, 0L));
			long more = each * rounds - back * (rounds - 1) - (output.equals(key) ? amount : 0);
			this.state.left.put(output, this.state.left.computeIfAbsent(output, this.stock::amount) + more);
		});
	}

	public Entry goal() {
		return this.goal;
	}

	public boolean isTooLong() {
		return this.visited > MAX_NODES;
	}

	public boolean isComplete() {
		return this.state.missing == 0 && !this.isTooLong();
	}

	public List<Node> tree() {
		return this.state.nodes;
	}

	public Map<Blueprint, Long> rounds() {
		return this.state.rounds;
	}

	/** What has to come out of the network before it can start. It was all there when the plan was made. */
	public Map<TransferVariant<?>, Long> taken() {
		return this.taken;
	}

	private Map<TransferVariant<?>, Long> countTaken() {
		Map<TransferVariant<?>, Long> taken = new LinkedHashMap<>();
		for (Node node : this.state.nodes) {
			if (node.stored > 0) {
				taken.merge(node.what.key(), node.stored, Long::sum);
			}
		}

		// Things that are left over from one part of the plan can be used in another. The network does not have to bring those.
		this.state.nodes.forEach(node -> taken.computeIfPresent(node.what.key(), (key, amount) -> Math.min(amount, this.stock.amount(key))));
		taken.values().removeIf(amount -> amount <= 0);
		return taken;
	}

	/** How much memory it takes: every craft, and everything that goes into one. */
	public long size() {
		long size = 0;
		for (Map.Entry<Blueprint, Long> entry : this.state.rounds.entrySet()) {
			long parts = entry.getKey().inputs().stream().mapToLong(input -> Math.ceilDiv(input.entry().amount(), Keys.unit(input.entry().key()))).sum();
			size += entry.getValue() * (1 + parts);
		}

		return size;
	}

	public long crafts() {
		return this.state.rounds.values().stream().mapToLong(Long::longValue).sum();
	}
}
