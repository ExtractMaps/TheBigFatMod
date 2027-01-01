package com.extractmaps.bigfatmod.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import org.jspecify.annotations.Nullable;

/** The chest or tank behind a storage link. Others can change what is in it, so it has to be counted again now and then. */
public class ExternalStock implements Stock {
	/** What the chest looks like to the link right now. Null where there is no such storage. */
	public interface Target {
		@Nullable Storage<ItemVariant> items();

		@Nullable Storage<FluidVariant> fluids();

		boolean canRead();

		/** Whether the key may go in. */
		boolean takes(TransferVariant<?> key);

		boolean wants(TransferVariant<?> key);

		boolean deletes(TransferVariant<?> key);
	}

	private final Target target;
	private final List<Consumer<TransferVariant<?>>> watchers = new ArrayList<>();
	private Map<TransferVariant<?>, Long> amounts = Map.of();
	private final Changes changes = new Changes();
	private final Set<TransferVariant<?>> changed = new HashSet<>();

	public ExternalStock(Target target) {
		this.target = target;
	}

	/** Counts everything again, and tells about what changed. */
	public void refresh() {
		Map<TransferVariant<?>, Long> now = new HashMap<>();
		if (this.target.canRead()) {
			count(this.target.items(), now);
			count(this.target.fluids(), now);
		}

		Map<TransferVariant<?>, Long> before = this.amounts;
		if (now.equals(before)) {
			return;
		}

		this.amounts = now;
		Set<TransferVariant<?>> keys = new HashSet<>(before.keySet());
		keys.addAll(now.keySet());
		keys.removeIf(key -> before.getOrDefault(key, 0L).equals(now.getOrDefault(key, 0L)));
		for (Consumer<TransferVariant<?>> watcher : List.copyOf(this.watchers)) {
			keys.forEach(watcher);
		}
	}

	private static <T extends TransferVariant<?>> void count(@Nullable Storage<T> storage, Map<TransferVariant<?>, Long> amounts) {
		if (storage == null || !storage.supportsExtraction()) {
			return;
		}

		// Only what can really be taken counts. Machines hold on to their ingredients.
		try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
			for (StorageView<T> view : storage.nonEmptyViews()) {
				T key = view.getResource();
				long amount = view.extract(key, view.getAmount(), transaction);
				if (amount > 0) {
					amounts.merge(key, amount, Long::sum);
				}
			}
		}
	}

	/** Keeps the numbers right until the next time that it counts. */
	private void moved(TransferVariant<?> key, long amount, TransactionContext transaction) {
		if (this.target.canRead()) {
			this.changes.updateSnapshots(transaction);
			Map<TransferVariant<?>, Long> now = new HashMap<>(this.amounts);
			if (now.merge(key, amount, Long::sum) <= 0) {
				now.remove(key);
			}

			this.amounts = now;
			this.changed.add(key);
		}
	}

	private class Changes extends SnapshotParticipant<Map<TransferVariant<?>, Long>> {
		@Override
		protected Map<TransferVariant<?>, Long> createSnapshot() {
			return ExternalStock.this.amounts;
		}

		@Override
		protected void readSnapshot(Map<TransferVariant<?>, Long> snapshot) {
			ExternalStock.this.amounts = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			Set<TransferVariant<?>> keys = Set.copyOf(ExternalStock.this.changed);
			ExternalStock.this.changed.clear();
			for (Consumer<TransferVariant<?>> watcher : List.copyOf(ExternalStock.this.watchers)) {
				keys.forEach(watcher);
			}
		}
	}

	@Override
	public Map<TransferVariant<?>, Long> amounts() {
		return this.amounts;
	}

	@Override
	public boolean prefers(TransferVariant<?> key) {
		return this.amounts.containsKey(key) || this.target.wants(key);
	}

	@Override
	public boolean deletes(TransferVariant<?> key) {
		return this.target.deletes(key) && this.prefers(key) && this.target.takes(key);
	}

	@Override
	public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
		if (!this.target.takes(key)) {
			return 0;
		}

		long moved = 0;
		if (key instanceof ItemVariant item && this.target.items() instanceof Storage<ItemVariant> items) {
			moved = items.insert(item, amount, transaction);
		} else if (key instanceof FluidVariant fluid && this.target.fluids() instanceof Storage<FluidVariant> fluids) {
			moved = fluids.insert(fluid, amount, transaction);
		}

		if (moved > 0) {
			this.moved(key, moved, transaction);
		}

		return moved;
	}

	@Override
	public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
		if (!this.amounts.containsKey(key)) {
			return 0;
		}

		long moved = 0;
		if (key instanceof ItemVariant item && this.target.items() instanceof Storage<ItemVariant> items) {
			moved = items.extract(item, amount, transaction);
		} else if (key instanceof FluidVariant fluid && this.target.fluids() instanceof Storage<FluidVariant> fluids) {
			moved = fluids.extract(fluid, amount, transaction);
		}

		if (moved > 0) {
			this.moved(key, -moved, transaction);
		}

		return moved;
	}

	@Override
	public void watch(Consumer<TransferVariant<?>> watcher) {
		this.watchers.add(watcher);
	}

	@Override
	public void unwatch(Consumer<TransferVariant<?>> watcher) {
		this.watchers.remove(watcher);
	}
}
