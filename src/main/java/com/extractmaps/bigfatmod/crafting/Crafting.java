package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What a network can make, and who makes it. */
public final class Crafting {
	/** After an order that could not start, a device waits this many ticks before it asks again. */
	private static final int RETRY = 100;

	private final Network network;
	private @Nullable Map<TransferVariant<?>, List<Blueprint>> recipes;
	private final Map<Blueprint, List<DispatcherBlockEntity>> places = new HashMap<>();
	private final Map<TransferVariant<?>, Long> retries = new HashMap<>();

	public Crafting(Network network) {
		this.network = network;
	}

	/** A blueprint was put in or taken out, or a dispatcher started or stopped working. */
	public void blueprintsChanged() {
		this.recipes = null;
		this.places.clear();
	}

	private Map<TransferVariant<?>, List<Blueprint>> recipes() {
		if (this.recipes == null) {
			this.recipes = new LinkedHashMap<>();
			for (DispatcherBlockEntity dispatcher : this.dispatchers()) {
				for (Blueprint blueprint : dispatcher.blueprints()) {
					List<DispatcherBlockEntity> places = this.places.computeIfAbsent(blueprint, b -> new ArrayList<>());
					if (places.isEmpty()) {
						this.recipes.computeIfAbsent(blueprint.main().key(), key -> new ArrayList<>()).add(blueprint);
					}

					places.add(dispatcher);
				}
			}
		}

		return this.recipes;
	}

	/** Those that work, with the highest priority first. */
	private List<DispatcherBlockEntity> dispatchers() {
		return this.network
			.devices()
			.stream()
			.filter(NetworkDevice::isOnline)
			.filter(DispatcherBlockEntity.class::isInstance)
			.map(DispatcherBlockEntity.class::cast)
			.sorted(Comparator.comparingInt(DispatcherBlockEntity::priority).reversed())
			.toList();
	}

	/** Everything that it has a blueprint for. Not to be changed, and another one after every change. */
	public Set<TransferVariant<?>> craftable() {
		return this.recipes().keySet();
	}

	public List<DispatcherBlockEntity> places(Blueprint blueprint) {
		this.recipes();
		return this.places.getOrDefault(blueprint, List.of());
	}

	public List<MainframeBlockEntity> mainframes() {
		return this.network
			.devices()
			.stream()
			.filter(NetworkDevice::isOnline)
			.filter(MainframeBlockEntity.class::isInstance)
			.map(MainframeBlockEntity.class::cast)
			.filter(MainframeBlockEntity::isMain)
			.toList();
	}

	public CraftingPlan plan(TransferVariant<?> key, long amount) {
		return CraftingPlan.make(new Entry(key, Math.min(amount, CraftingPlan.MAX_ORDER * com.extractmaps.bigfatmod.storage.Keys.unit(key))), this.network.stock(), k -> this.recipes().getOrDefault(k, List.of()));
	}

	/** The smallest free mainframe that the plan fits into, or null. */
	public @Nullable MainframeBlockEntity free(CraftingPlan plan, boolean forPlayer) {
		return this.mainframes()
			.stream()
			.filter(mainframe -> mainframe.isFree() && mainframe.use().allows(forPlayer) && mainframe.memory() >= plan.size())
			.min(Comparator.comparingLong(MainframeBlockEntity::memory))
			.orElse(null);
	}

	/** Returns whether the work has begun. */
	public boolean start(CraftingPlan plan, @Nullable ServerPlayer player) {
		MainframeBlockEntity mainframe = plan.isComplete() && plan.crafts() > 0 ? this.free(plan, player != null) : null;
		return mainframe != null && mainframe.start(plan, this.network.stock(), player);
	}

	/** An order from a device. It can ask again and again, and only gets one job at a time. */
	public void keepMaking(ServerLevel level, TransferVariant<?> key, long amount) {
		long now = level.getGameTime();
		if (!this.recipes().containsKey(key) || this.retries.getOrDefault(key, 0L) > now || this.mainframes().stream().anyMatch(mainframe -> mainframe.makes(key))) {
			return;
		}

		if (!this.start(this.plan(key, amount), null)) {
			this.retries.put(key, now + RETRY);
		}
	}

	/** Everything that some job waits for. */
	public Set<TransferVariant<?>> awaited() {
		Set<TransferVariant<?>> awaited = new java.util.HashSet<>();
		this.mainframes().forEach(mainframe -> awaited.addAll(mainframe.awaited()));
		return awaited;
	}
}
