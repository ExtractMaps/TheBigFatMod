package com.extractmaps.bigfatmod.fluid;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class TankBlockEntity extends SyncedBlockEntity {
	private static final int SETTLE_INTERVAL = 10;
	private static final int MAX_HEIGHT = 64;

	private final FluidTank tank = new FluidTank(this::capacity, fluid -> true, this::contentsChanged);

	public TankBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TANK, pos, state);
	}

	private long capacity() {
		return ((TankBlock)this.getBlockState().getBlock()).buckets() * FluidConstants.BUCKET;
	}

	/** Only tanks of one sort join. */
	private @Nullable TankBlockEntity tankAt(BlockPos pos) {
		return this.level.getBlockEntity(pos) instanceof TankBlockEntity tank && tank.getBlockState().is(this.getBlockState().getBlock()) ? tank : null;
	}

	/** All tanks on top of each other as one. It fills from the bottom and empties from the top. */
	public Column column() {
		BlockPos bottom = this.worldPosition;
		for (int i = 0; i < MAX_HEIGHT && this.tankAt(bottom.below()) != null; i++) {
			bottom = bottom.below();
		}

		List<FluidTank> tanks = new ArrayList<>();
		for (TankBlockEntity part = this.tankAt(bottom); part != null && tanks.size() < MAX_HEIGHT; part = this.tankAt(bottom)) {
			tanks.add(part.tank);
			bottom = bottom.above();
		}

		return new Column(tanks);
	}

	public static class Column extends CombinedStorage<FluidVariant, FluidTank> {
		Column(List<FluidTank> bottomToTop) {
			super(bottomToTop);
		}

		/** The fluids of two tanks that were put together may differ. Then the column takes only the lowest one. */
		public FluidVariant fluid() {
			return this.parts.stream().filter(part -> !part.isResourceBlank()).map(FluidTank::getResource).findFirst().orElse(FluidVariant.blank());
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			FluidVariant fluid = this.fluid();
			return fluid.isBlank() || fluid.equals(resource) ? super.insert(resource, maxAmount, transaction) : 0;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			long taken = 0;
			for (FluidTank part : this.parts.reversed()) {
				taken += part.extract(resource, maxAmount - taken, transaction);
			}

			return taken;
		}

		public long amount() {
			return this.parts.stream().mapToLong(FluidTank::getAmount).sum();
		}
	}

	void serverTick(ServerLevel level) {
		// A full tank may have been put above an empty one.
		if ((level.getGameTime() + this.worldPosition.asLong()) % SETTLE_INTERVAL == 0
			&& this.tank.amount > 0
			&& level.getBlockEntity(this.worldPosition.below()) instanceof TankBlockEntity below
			&& below.tank.room() > 0) {
			StorageUtil.move(this.tank, below.tank, fluid -> true, Long.MAX_VALUE, null);
		}

		this.syncTick(level);
	}

	@Override
	protected void contentsChanged() {
		super.contentsChanged();
		if (this.level != null) {
			this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
		}
	}

	public Component status() {
		Column column = this.column();
		FluidVariant fluid = column.fluid();
		return fluid.isBlank()
			? Component.translatable("message.bigfatmod.tank.empty", buckets(column.parts.size() * this.capacity()))
			: Component.translatable(
				"message.bigfatmod.tank", FluidVariantAttributes.getName(fluid), buckets(column.amount()), buckets(column.parts.size() * this.capacity())
			);
	}

	/** An amount as a number of buckets, with one decimal where it has one. */
	public static String buckets(long droplets) {
		String text = String.format(Locale.ROOT, "%.1f", (double)droplets / FluidConstants.BUCKET);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}

	@Override
	public Fluid shownFluid() {
		return this.tank.fluid();
	}

	@Override
	public float shownFill() {
		return (float)this.tank.amount / this.capacity();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.tank.readValue(input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.tank.writeValue(output);
	}
}
