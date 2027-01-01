package com.extractmaps.bigfatmod.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/**
 * All cells and linked chests of a network as one. It keeps a running total, so that nothing ever has to look through every cell to find out what there is.
 */
public class NetworkStock implements Stock {
	/** One place to store things, and how early it fills up. */
	public record Source(Stock stock, int priority) {
	}

	private final List<Source> sources;
	private final Map<TransferVariant<?>, Long> totals = new HashMap<>();
	private final List<Consumer<TransferVariant<?>>> watchers = new ArrayList<>();
	private final Consumer<TransferVariant<?>> cellWatcher = this::recount;

	public NetworkStock(List<Source> sources) {
		this.sources = sources.stream().sorted(Comparator.comparingInt(Source::priority).reversed()).toList();
		for (Source source : this.sources) {
			source.stock.amounts().forEach((key, amount) -> this.totals.merge(key, amount, Long::sum));
			source.stock.watch(this.cellWatcher);
		}
	}

	/** Has to be called once this is no longer used, because the cells live on. */
	public void close() {
		this.sources.forEach(source -> source.stock.unwatch(this.cellWatcher));
	}

	private void recount(TransferVariant<?> key) {
		long total = 0;
		for (Source source : this.sources) {
			total += source.stock.amount(key);
		}

		if (total == 0) {
			this.totals.remove(key);
		} else {
			this.totals.put(key, total);
		}

		for (Consumer<TransferVariant<?>> watcher : List.copyOf(this.watchers)) {
			watcher.accept(key);
		}
	}

	public List<Source> sources() {
		return this.sources;
	}

	@Override
	public Map<TransferVariant<?>, Long> amounts() {
		return Collections.unmodifiableMap(this.totals);
	}

	/** Fills the highest priority first. Of those that are equal, cells that already hold the thing come first. */
	@Override
	public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
		long left = amount;
		int start = 0;
		while (start < this.sources.size() && left > 0) {
			int end = start;
			while (end < this.sources.size() && this.sources.get(end).priority == this.sources.get(start).priority) {
				end++;
			}

			// The first round must not change what the second one sees, so the answers are kept.
			List<Source> others = new ArrayList<>();
			for (Source source : this.sources.subList(start, end)) {
				if (!source.stock.prefers(key)) {
					others.add(source);
				} else if (left > 0) {
					left -= source.stock.insert(key, left, transaction);
				}
			}

			for (Source source : others) {
				if (left > 0) {
					left -= source.stock.insert(key, left, transaction);
				}
			}

			start = end;
		}

		if (left > 0 && this.sources.stream().anyMatch(source -> source.stock.deletes(key))) {
			left = 0;
		}

		return amount - left;
	}

	@Override
	public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
		long left = amount;
		for (Source source : this.sources.reversed()) {
			if (left > 0) {
				left -= source.stock.extract(key, left, transaction);
			}
		}

		return amount - left;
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
