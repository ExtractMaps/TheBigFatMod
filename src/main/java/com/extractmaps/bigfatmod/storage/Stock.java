package com.extractmaps.bigfatmod.storage;

import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/** Something that holds many kinds of items and fluids: one cell, or a whole network. */
public interface Stock {
	/** Everything in it. Only for reading. */
	Map<TransferVariant<?>, Long> amounts();

	/** @return how much went in */
	long insert(TransferVariant<?> key, long amount, TransactionContext transaction);

	/** @return how much came out */
	long extract(TransferVariant<?> key, long amount, TransactionContext transaction);

	/** Calls back with every key whose amount changed. */
	void watch(Consumer<TransferVariant<?>> watcher);

	void unwatch(Consumer<TransferVariant<?>> watcher);

	/** Whether the key should go here before it goes to others of the same priority. */
	default boolean prefers(TransferVariant<?> key) {
		return this.amounts().containsKey(key);
	}

	/** Whether the rest of this is deleted once there is no more room for it. */
	default boolean deletes(TransferVariant<?> key) {
		return false;
	}

	default long amount(TransferVariant<?> key) {
		return this.amounts().getOrDefault(key, 0L);
	}
}
