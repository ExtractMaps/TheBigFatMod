package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.ExternalStock;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Makes the chest or tank in front a part of the network's storage. */
public class StorageLinkBlockEntity extends LogisticsBlockEntity {
	public static final int ONLY_READ = 1;
	public static final int ONLY_WRITE = 2;
	private static final int POWER_USE = 2;

	private final ExternalStock stock = new ExternalStock(new ExternalStock.Target() {
		@Override
		public @Nullable Storage<ItemVariant> items() {
			return StorageLinkBlockEntity.this.targetItems();
		}

		@Override
		public @Nullable Storage<FluidVariant> fluids() {
			return StorageLinkBlockEntity.this.targetFluids();
		}

		@Override
		public boolean canRead() {
			return StorageLinkBlockEntity.this.option != ONLY_WRITE;
		}

		@Override
		public boolean takes(TransferVariant<?> key) {
			return StorageLinkBlockEntity.this.option != ONLY_READ && StorageLinkBlockEntity.this.allows(key);
		}

		@Override
		public boolean wants(TransferVariant<?> key) {
			return !StorageLinkBlockEntity.this.cards.has(Card.INVERT) && StorageLinkBlockEntity.this.lists(key);
		}

		@Override
		public boolean deletes(TransferVariant<?> key) {
			return StorageLinkBlockEntity.this.cards.has(Card.OVERFLOW);
		}
	});
	private boolean skips;

	public StorageLinkBlockEntity(BlockPos pos, BlockState state) {
		super(Logistics.STORAGE_LINK, ModBlockEntities.STORAGE_LINK, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected List<NetworkStock.Source> cells() {
		return List.of(new NetworkStock.Source(this.stock, this.priority));
	}

	@Override
	protected void slowTick(ServerLevel level) {
		this.skips = !this.skips;
		if (!this.skips) {
			this.stock.refresh();
		}
	}

	@Override
	protected void settingsChanged() {
		super.settingsChanged();
		if (this.level != null && !this.level.isClientSide()) {
			this.stock.refresh();
			this.cellsChanged();
		}
	}

	@Override
	protected long number(LogisticsMenu.Value value) {
		return value == LogisticsMenu.Value.AMOUNT
			? this.stock.amounts().entrySet().stream().mapToLong(entry -> Math.ceilDiv(entry.getValue(), com.extractmaps.bigfatmod.storage.Keys.unit(entry.getKey()))).sum()
			: super.number(value);
	}
}
