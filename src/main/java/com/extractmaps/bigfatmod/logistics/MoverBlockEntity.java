package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.storage.StockStorage;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The importer, which takes out of the block in front, and the exporter, which puts things into it. */
public class MoverBlockEntity extends LogisticsBlockEntity {
	/** Items in one round. Every speed card doubles it. */
	private static final int ITEMS = 8;
	/** A bucket moves as fast as this many items. */
	private static final int ITEMS_PER_BUCKET = 8;
	private static final int POWER_USE = 2;

	/** Where the exporter starts next time, so that everything on its list gets a turn. */
	private int next;

	public MoverBlockEntity(BlockPos pos, BlockState state) {
		super(state.is(ModBlocks.IMPORTER) ? Logistics.IMPORTER : Logistics.EXPORTER, ModBlockEntities.MOVER, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	private long items() {
		return (long)ITEMS << this.cards.count(Card.SPEED);
	}

	private long droplets() {
		return this.items() * FluidConstants.BUCKET / ITEMS_PER_BUCKET;
	}

	@Override
	protected boolean work(ServerLevel level, Network network) {
		Storage<ItemVariant> items = this.targetItems();
		Storage<FluidVariant> fluids = this.targetFluids();
		if (items == null && fluids == null || !network.usePower(1)) {
			return false;
		}

		return this.kind == Logistics.IMPORTER ? this.takeIn(network.stock(), items, fluids) : this.giveOut(level, network, items, fluids);
	}

	private boolean takeIn(Stock stock, @Nullable Storage<ItemVariant> items, @Nullable Storage<FluidVariant> fluids) {
		long moved = items == null ? 0 : StorageUtil.move(items, StockStorage.items(stock), this::allows, this.items(), null);
		moved += fluids == null ? 0 : StorageUtil.move(fluids, StockStorage.fluids(stock), this::allows, this.droplets(), null);
		return moved > 0;
	}

	private boolean giveOut(ServerLevel level, Network network, @Nullable Storage<ItemVariant> items, @Nullable Storage<FluidVariant> fluids) {
		List<TransferVariant<?>> wanted = this.listed();
		for (int i = 0; i < wanted.size(); i++) {
			TransferVariant<?> key = this.inStock(network.stock(), wanted.get((this.next + i) % wanted.size()));
			long most = key instanceof ItemVariant ? this.items() : this.droplets();
			try (Transaction transaction = Transaction.openOuter()) {
				long room;
				try (Transaction test = transaction.openNested()) {
					room = insert(key, most, items, fluids, test);
				}

				long taken = room == 0 ? 0 : network.stock().extract(key, room, transaction);
				if (taken > 0 && insert(key, taken, items, fluids, transaction) == taken) {
					transaction.commit();
					this.next = (this.next + i + 1) % wanted.size();
					return true;
				} else if (room > 0 && taken == 0 && this.cards.has(Card.CRAFTING)) {
					transaction.abort();
					network.crafting().keepMaking(level, key, Math.max(Keys.unit(key), room));
				}
			}
		}

		return false;
	}

	/** With a match any card, this can be a damaged or named one. */
	private TransferVariant<?> inStock(Stock stock, TransferVariant<?> key) {
		if (!this.cards.has(Card.MATCH_ANY) || stock.amount(key) > 0) {
			return key;
		}

		return stock.amounts().keySet().stream().filter(other -> Keys.same(key, other, true)).findFirst().orElse(key);
	}

	private static long insert(
		TransferVariant<?> key, long amount, @Nullable Storage<ItemVariant> items, @Nullable Storage<FluidVariant> fluids, Transaction transaction
	) {
		if (key instanceof ItemVariant item) {
			return items == null ? 0 : items.insert(item, amount, transaction);
		}

		return fluids == null ? 0 : fluids.insert((FluidVariant)key, amount, transaction);
	}

	@Override
	protected long number(LogisticsMenu.Value value) {
		// How many items it moves in a second.
		return value == LogisticsMenu.Value.AMOUNT ? this.items() * 20 / INTERVAL : super.number(value);
	}
}
