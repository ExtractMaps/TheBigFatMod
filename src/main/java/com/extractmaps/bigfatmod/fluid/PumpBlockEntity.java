package com.extractmaps.bigfatmod.fluid;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public class PumpBlockEntity extends RotationBlockEntity {
	public static final int POWER = 4;
	private static final int INTERVAL = 5;
	/** For each RPM and tick. At the speed of a hand crank that is about a bucket a second. */
	private static final long AMOUNT = FluidTank.MILLIBUCKET * 3 / 2;

	private boolean moving;

	public PumpBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.PUMP, pos, state);
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) {
			return;
		}

		this.moving = false;
		long amount = (long)(Math.abs(this.speed()) * AMOUNT * INTERVAL);
		if (amount == 0) {
			return;
		}

		Direction facing = this.getBlockState().getValue(PumpBlock.FACING);
		List<Storage<FluidVariant>> targets = FluidPipes.reach(level, this.worldPosition, facing);
		if (targets.isEmpty()) {
			return;
		}

		BlockPos behind = this.worldPosition.relative(facing.getOpposite());
		FluidState source = level.isLoaded(behind) ? level.getFluidState(behind) : Fluids.EMPTY.defaultFluidState();
		if (source.isSourceOfType(Fluids.WATER)) {
			this.moving = FluidPipes.share(targets, FluidVariant.of(Fluids.WATER), amount, 1) > 0;
			return;
		}

		for (Storage<FluidVariant> storage : FluidPipes.reach(level, this.worldPosition, facing.getOpposite())) {
			if (storage.supportsExtraction() && this.pumpFrom(storage, targets, amount)) {
				this.moving = true;
				return;
			}
		}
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

	@Override
	public Component status() {
		return this.speed() != 0.0F && !this.moving ? Component.translatable("message.bigfatmod.pump.idle") : super.status();
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() != this.getBlockState().getValue(PumpBlock.FACING).getAxis();
	}

	@Override
	public int powerUsed() {
		return POWER;
	}
}
