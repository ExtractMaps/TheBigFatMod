package com.extractmaps.bigfatmod.storage;

import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/** The items or the fluids of a stock, in the shape that hoppers, buckets and other mods understand. */
public final class StockStorage<T extends TransferVariant<?>> implements Storage<T> {
	private final Stock stock;
	private final Class<T> type;

	private StockStorage(Stock stock, Class<T> type) {
		this.stock = stock;
		this.type = type;
	}

	public static Storage<ItemVariant> items(Stock stock) {
		return new StockStorage<>(stock, ItemVariant.class);
	}

	public static Storage<FluidVariant> fluids(Stock stock) {
		return new StockStorage<>(stock, FluidVariant.class);
	}

	@Override
	public long insert(T resource, long maxAmount, TransactionContext transaction) {
		return this.stock.insert(resource, maxAmount, transaction);
	}

	@Override
	public long extract(T resource, long maxAmount, TransactionContext transaction) {
		return this.stock.extract(resource, maxAmount, transaction);
	}

	@Override
	public Iterator<StorageView<T>> iterator() {
		List<StorageView<T>> views = this.stock.amounts().keySet().stream().filter(this.type::isInstance).<StorageView<T>>map(key -> new View(this.type.cast(key))).toList();
		return views.iterator();
	}

	private class View implements StorageView<T> {
		private final T key;

		View(T key) {
			this.key = key;
		}

		@Override
		public long extract(T resource, long maxAmount, TransactionContext transaction) {
			return resource.equals(this.key) ? StockStorage.this.extract(resource, maxAmount, transaction) : 0;
		}

		@Override
		public boolean isResourceBlank() {
			return this.getAmount() == 0;
		}

		@Override
		public T getResource() {
			return this.key;
		}

		@Override
		public long getAmount() {
			return StockStorage.this.stock.amount(this.key);
		}

		@Override
		public long getCapacity() {
			return Long.MAX_VALUE;
		}
	}
}
