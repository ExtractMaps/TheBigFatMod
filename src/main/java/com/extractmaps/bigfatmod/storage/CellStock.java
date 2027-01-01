package com.extractmaps.bigfatmod.storage;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The contents of a cell while something uses it. They are only written back to the item by {@link #save()}, because that copies the whole list.
 * Whoever owns this has to do that before anyone else gets to see the item.
 */
public class CellStock extends SnapshotParticipant<Map<TransferVariant<?>, Long>> implements Stock {
	/** How many different things fit in one cell. */
	public static final int MAX_KINDS = 63;

	private final ItemStack stack;
	private final CellItem cell;
	private final CellFilter filter;
	private final List<Card> cards;
	private final List<Consumer<TransferVariant<?>>> watchers = new ArrayList<>();
	private final Set<TransferVariant<?>> touched = new HashSet<>();
	private Map<TransferVariant<?>, Long> amounts = new LinkedHashMap<>();
	private long total;
	private boolean unsaved;

	private CellStock(ItemStack stack, CellItem cell) {
		this.stack = stack;
		this.cell = cell;
		this.filter = stack.getOrDefault(ModComponents.CELL_FILTER, CellFilter.NONE);
		this.cards = stack.getOrDefault(ModComponents.CARDS, List.of());
		for (CellContents.Entry entry : stack.getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY).entries()) {
			this.amounts.merge(entry.key(), entry.amount(), Long::sum);
			this.total += entry.amount();
		}
	}

	/** Null if the item is not a cell. */
	public static @Nullable CellStock open(ItemStack stack) {
		return stack.getItem() instanceof CellItem cell ? new CellStock(stack, cell) : null;
	}

	public void save() {
		if (this.unsaved) {
			this.unsaved = false;
			if (this.amounts.isEmpty()) {
				this.stack.remove(ModComponents.CELL_CONTENTS);
			} else {
				this.stack.set(
					ModComponents.CELL_CONTENTS, new CellContents(this.amounts.entrySet().stream().map(e -> new CellContents.Entry(e.getKey(), e.getValue())).toList())
				);
			}
		}
	}

	@Override
	public Map<TransferVariant<?>, Long> amounts() {
		return Collections.unmodifiableMap(this.amounts);
	}

	public long total() {
		return this.total;
	}

	/** In items, or in droplets for a fluid cell. */
	public long capacity() {
		return this.cell.capacity();
	}

	/** From 0 to 1. A cell that can't take another kind counts as full only once it has no room left. */
	public float fill() {
		return (float)((double)this.total / this.capacity());
	}

	/** Whether the cell already holds the key or is set to hold it. */
	@Override
	public boolean prefers(TransferVariant<?> key) {
		return this.amounts.containsKey(key) || this.filter.wants(key, this.cards.contains(Card.MATCH_ANY));
	}

	@Override
	public boolean deletes(TransferVariant<?> key) {
		return this.cards.contains(Card.OVERFLOW) && this.prefers(key) && this.takes(key);
	}

	private boolean takes(TransferVariant<?> key) {
		if (!(this.cell.isForFluids() ? key instanceof FluidVariant : key instanceof ItemVariant) || !this.filter.allows(key, this.cards.contains(Card.MATCH_ANY))) {
			return false;
		}

		// A cell with things in it can't go into another one, or storage would never end.
		return !(key instanceof ItemVariant item && item.getItem() instanceof CellItem && !CellItem.isEmpty(item.toStack()));
	}

	@Override
	public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(key, amount);
		boolean known = this.amounts.containsKey(key);
		long moved = Math.min(amount, this.capacity() - this.total);
		if (this.cards.contains(Card.EVEN_SPLIT)) {
			int kinds = this.filter.keys().isEmpty() || this.filter.except() ? MAX_KINDS : this.filter.keys().size();
			moved = Math.min(moved, this.capacity() / kinds - this.amounts.getOrDefault(key, 0L));
		}

		if (moved <= 0 || !this.takes(key) || !known && this.amounts.size() >= MAX_KINDS) {
			return 0;
		}

		this.updateSnapshots(transaction);
		this.amounts.merge(key, moved, Long::sum);
		this.total += moved;
		this.touched.add(key);
		return moved;
	}

	@Override
	public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
		StoragePreconditions.notBlankNotNegative(key, amount);
		long stored = this.amounts.getOrDefault(key, 0L);
		long moved = Math.min(amount, stored);
		if (moved <= 0) {
			return 0;
		}

		this.updateSnapshots(transaction);
		if (moved == stored) {
			this.amounts.remove(key);
		} else {
			this.amounts.put(key, stored - moved);
		}

		this.total -= moved;
		this.touched.add(key);
		return moved;
	}

	@Override
	protected Map<TransferVariant<?>, Long> createSnapshot() {
		return new LinkedHashMap<>(this.amounts);
	}

	@Override
	protected void readSnapshot(Map<TransferVariant<?>, Long> snapshot) {
		this.amounts = new LinkedHashMap<>(snapshot);
		this.total = this.amounts.values().stream().mapToLong(Long::longValue).sum();
	}

	@Override
	protected void onFinalCommit() {
		this.unsaved = true;
		List<TransferVariant<?>> changed = List.copyOf(this.touched);
		this.touched.clear();
		for (Consumer<TransferVariant<?>> watcher : List.copyOf(this.watchers)) {
			changed.forEach(watcher);
		}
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
