package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.Fuel;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerReach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Burns fuel for power. The fire waits while there is no room for more power, so that none is wasted. */
public class FuelGeneratorBlockEntity extends DeviceBlockEntity {
	static final long GIVEN_PER_TICK = 400;

	private final PowerReach reach;
	private int burnLeft;
	private int burnTotal;
	private long made;

	public FuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.reach = new PowerReach(pos);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		this.made = 0;
		super.serverTick(level);
		if (this.power > 0) {
			this.power -= this.reach.give(level, Math.min(this.power, GIVEN_PER_TICK), true);
			this.setChangedQuietly();
		}
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		long amount = Power.made(level, this.device.rate());
		if (this.capacity() - this.power < amount) {
			return DeviceStatus.POWER_FULL;
		}

		if (this.burnLeft == 0) {
			this.burnLeft = Fuel.burnOne(level, this, 0);
			this.burnTotal = this.burnLeft;
		}

		if (this.burnLeft == 0) {
			return DeviceStatus.NO_FUEL;
		}

		this.burnLeft--;
		this.made = amount;
		this.power += amount;
		return DeviceStatus.WORKING;
	}

	@Override
	protected float laneProgress(int lane) {
		return this.burnTotal == 0 ? 0.0F : (float)this.burnLeft / this.burnTotal;
	}

	/** The fuel that is left. */
	@Override
	public float progress() {
		return this.burnLeft > 0 ? this.laneProgress(0) : -1.0F;
	}

	@Override
	protected long value(Value value) {
		return value == Value.IN ? this.made : super.value(value);
	}

	/** An empty bucket can go, so that lava keeps coming by hopper. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return !Fuel.isFuel(stack);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.burnLeft = input.getIntOr("burn_left", 0);
		this.burnTotal = input.getIntOr("burn_total", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("burn_left", this.burnLeft);
		output.putInt("burn_total", this.burnTotal);
	}
}
