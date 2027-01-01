package com.extractmaps.bigfatmod.fluid;

import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PumpBlockEntity extends BlockEntity implements PowerHolder {
	/** NV a tick while it moves something. */
	public static final int POWER = 5;
	private static final int INTERVAL = 5;
	private static final long CAPACITY = 1000;
	/** Two buckets a second. */
	private static final long AMOUNT = 100 * FluidTank.MILLIBUCKET;

	private long power;
	private boolean moving;

	public PumpBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.PUMP, pos, state);
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) {
			return;
		}

		this.moving = this.power >= POWER * INTERVAL && !level.hasNeighborSignal(this.worldPosition) && this.pump(level, AMOUNT * INTERVAL);
		if (this.moving) {
			this.power -= POWER * INTERVAL;
			level.blockEntityChanged(this.worldPosition);
		}
	}

	/** @return whether anything moved */
	private boolean pump(ServerLevel level, long amount) {
		Direction facing = this.getBlockState().getValue(PumpBlock.FACING);
		List<Storage<FluidVariant>> targets = FluidPipes.reach(level, this.worldPosition, facing);
		if (targets.isEmpty()) {
			return false;
		}

		BlockPos behind = this.worldPosition.relative(facing.getOpposite());
		FluidState source = level.isLoaded(behind) ? level.getFluidState(behind) : Fluids.EMPTY.defaultFluidState();
		if (source.isSourceOfType(Fluids.WATER)) {
			return FluidPipes.share(targets, FluidVariant.of(Fluids.WATER), amount, 1) > 0;
		}

		for (Storage<FluidVariant> storage : FluidPipes.reach(level, this.worldPosition, facing.getOpposite())) {
			if (storage.supportsExtraction() && this.pumpFrom(storage, targets, amount)) {
				return true;
			}
		}

		return false;
	}

	private boolean pumpFrom(Storage<FluidVariant> storage, List<Storage<FluidVariant>> targets, long amount) {
		for (StorageView<FluidVariant> view : storage.nonEmptyViews()) {
			FluidVariant fluid = view.getResource();
			long available;
			try (Transaction attempt = Transaction.openOuter()) {
				available = storage.extract(fluid, amount, attempt);
			}

			long moved = FluidPipes.share(targets, fluid, available, 1);
			if (moved > 0) {
				try (Transaction transaction = Transaction.openOuter()) {
					storage.extract(fluid, moved, transaction);
					transaction.commit();
				}

				return true;
			}
		}

		return false;
	}

	/** The quality of life mod finds this by name. */
	public Component status() {
		String text = this.moving ? "moving" : this.level != null && this.level.hasNeighborSignal(this.worldPosition) ? "off" : this.power < POWER * INTERVAL ? "no_power" : "idle";
		return Component.translatable("message.bigfatmod.pump." + text);
	}

	@Override
	public Role role() {
		return Role.USES;
	}

	@Override
	public long stored() {
		return this.power;
	}

	@Override
	public long capacity() {
		return CAPACITY;
	}

	@Override
	public long insert(long amount) {
		long moved = Math.clamp(CAPACITY - this.power, 0, amount);
		if (moved > 0) {
			this.power += moved;
			this.level.blockEntityChanged(this.worldPosition);
		}

		return moved;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.power = input.getLongOr("power", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong("power", this.power);
	}
}
