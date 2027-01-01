package com.extractmaps.bigfatmod.fluid;

import java.util.function.LongSupplier;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.world.level.material.Fluid;

/** Room for one fluid. Amounts are in Fabric's droplets, and everything a player reads is in buckets or ingots. */
public class FluidTank extends SingleFluidStorage {
	/** A thousandth of a bucket. */
	public static final long MILLIBUCKET = FluidConstants.BUCKET / 1000;

	private final LongSupplier capacity;
	private final Predicate<Fluid> accepts;
	private final Runnable onChange;

	public FluidTank(LongSupplier capacity, Predicate<Fluid> accepts, Runnable onChange) {
		this.capacity = capacity;
		this.accepts = accepts;
		this.onChange = onChange;
	}

	public FluidTank(long capacity, Predicate<Fluid> accepts, Runnable onChange) {
		this(() -> capacity, accepts, onChange);
	}

	@Override
	protected long getCapacity(FluidVariant variant) {
		return this.capacity.getAsLong();
	}

	@Override
	protected boolean canInsert(FluidVariant variant) {
		return this.accepts.test(variant.getFluid());
	}

	@Override
	protected void onFinalCommit() {
		this.onChange.run();
	}

	public Fluid fluid() {
		return this.variant.getFluid();
	}

	public long room() {
		return Math.max(0, this.getCapacity() - this.amount);
	}

	/** Takes out what the owner uses up itself. */
	public void use(long amount) {
		this.set(this.variant, Math.max(0, this.amount - amount));
	}

	/** Puts in what the owner makes itself. */
	public void add(Fluid fluid, long amount) {
		this.set(FluidVariant.of(fluid), this.amount + amount);
	}

	public void clear() {
		this.set(FluidVariant.blank(), 0);
	}

	private void set(FluidVariant variant, long amount) {
		this.amount = amount;
		this.variant = amount == 0 ? FluidVariant.blank() : variant;
		this.onChange.run();
	}
}
