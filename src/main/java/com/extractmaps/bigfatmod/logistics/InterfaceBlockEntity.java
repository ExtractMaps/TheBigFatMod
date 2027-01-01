package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.storage.StockStorage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Keeps nine chosen things ready for the blocks around it. Whatever they put in goes into the network. */
public class InterfaceBlockEntity extends LogisticsBlockEntity {
	public static final int ROW = 9;
	private static final int POWER_USE = 3;

	private final Row row = new Row();
	private final Storage<ItemVariant> items = StockStorage.items(this.row);
	private final Storage<FluidVariant> fluids = StockStorage.fluids(this.row);

	public InterfaceBlockEntity(BlockPos pos, BlockState state) {
		super(Logistics.INTERFACE, ModBlockEntities.INTERFACE, pos, state);
	}

	/** What it holds right now. */
	public CellContents.@Nullable Entry held(int slot) {
		return this.row.held[slot];
	}

	public Storage<ItemVariant> items(@Nullable Direction side) {
		return this.items;
	}

	public Storage<FluidVariant> fluids(@Nullable Direction side) {
		return this.fluids;
	}

	/** Hands out some of what is in a slot. */
	ItemStack take(int slot) {
		CellContents.Entry entry = this.row.held[slot];
		if (entry == null || !(entry.key() instanceof ItemVariant item)) {
			return ItemStack.EMPTY;
		}

		int count = (int)Math.min(entry.amount(), item.toStack().getMaxStackSize());
		this.row.change(slot, item, entry.amount() - count);
		this.setChanged();
		return item.toStack(count);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected boolean work(ServerLevel level, Network network) {
		boolean moved = false;
		for (int slot = 0; slot < ROW; slot++) {
			CellContents.Entry wanted = this.list[slot];
			CellContents.Entry held = this.row.held[slot];
			long target = wanted != null && held != null && wanted.key().equals(held.key()) ? wanted.amount() : 0;
			if (held != null && held.amount() > target) {
				long back = transfer(network.stock(), held.key(), held.amount() - target, true);
				this.row.change(slot, held.key(), held.amount() - back);
				moved |= back > 0;
				held = this.row.held[slot];
			}

			if (wanted == null || held != null && !held.key().equals(wanted.key())) {
				continue;
			}

			long has = held == null ? 0 : held.amount();
			long missing = wanted.amount() - has;
			if (missing > 0) {
				long got = transfer(network.stock(), wanted.key(), missing, false);
				this.row.change(slot, wanted.key(), has + got);
				moved |= got > 0;
				if (got < missing && this.cards.has(Card.CRAFTING)) {
					network.crafting().keepMaking(level, wanted.key(), missing - got);
				}
			}
		}

		if (moved) {
			network.usePower(1);
			this.setChangedQuietly();
		}

		return moved;
	}

	private static long transfer(Stock stock, TransferVariant<?> key, long amount, boolean in) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = in ? stock.insert(key, amount, transaction) : stock.extract(key, amount, transaction);
			transaction.commit();
			return moved;
		}
	}

	/** Takes come out of the slots, and everything that is put in goes straight into the network. */
	private class Row extends SnapshotParticipant<CellContents.@Nullable Entry[]> implements Stock {
		private CellContents.@Nullable Entry[] held = new CellContents.Entry[ROW];

		private void change(int slot, TransferVariant<?> key, long amount) {
			this.held[slot] = amount == 0 ? null : new CellContents.Entry(key, amount);
		}

		@Override
		public Map<TransferVariant<?>, Long> amounts() {
			Map<TransferVariant<?>, Long> amounts = new HashMap<>();
			for (CellContents.Entry entry : this.held) {
				if (entry != null) {
					amounts.merge(entry.key(), entry.amount(), Long::sum);
				}
			}

			return amounts;
		}

		@Override
		public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
			Stock stock = InterfaceBlockEntity.this.stock();
			return stock == null ? 0 : stock.insert(key, amount, transaction);
		}

		@Override
		public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
			long left = amount;
			for (int slot = 0; slot < ROW && left > 0; slot++) {
				CellContents.Entry entry = this.held[slot];
				if (entry != null && entry.key().equals(key)) {
					long moved = Math.min(left, entry.amount());
					this.updateSnapshots(transaction);
					this.change(slot, key, entry.amount() - moved);
					left -= moved;
				}
			}

			return amount - left;
		}

		@Override
		public void watch(Consumer<TransferVariant<?>> watcher) {
		}

		@Override
		public void unwatch(Consumer<TransferVariant<?>> watcher) {
		}

		@Override
		protected CellContents.@Nullable Entry[] createSnapshot() {
			return this.held.clone();
		}

		@Override
		protected void readSnapshot(CellContents.@Nullable Entry[] snapshot) {
			this.held = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			InterfaceBlockEntity.this.setChangedQuietly();
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		for (int slot = 0; slot < ROW && this.level != null; slot++) {
			for (ItemStack stack = this.take(slot); !stack.isEmpty(); stack = this.take(slot)) {
				Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
			}
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (int slot = 0; slot < ROW; slot++) {
			this.row.held[slot] = input.read("held_" + slot, CellContents.Entry.CODEC).orElse(null);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		for (int slot = 0; slot < ROW; slot++) {
			output.storeNullable("held_" + slot, CellContents.Entry.CODEC, this.row.held[slot]);
		}
	}
}
