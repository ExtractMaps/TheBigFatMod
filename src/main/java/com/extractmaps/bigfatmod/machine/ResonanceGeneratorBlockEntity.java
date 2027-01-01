package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerReach;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** A small trickle of power for nothing. Only one in every group of connected blocks works. */
public class ResonanceGeneratorBlockEntity extends DeviceBlockEntity {
	private final PowerReach reach;
	private long made;

	public ResonanceGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.reach = new PowerReach(pos);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		this.made = 0;
		super.serverTick(level);
		if (this.power > 0) {
			this.power -= this.reach.give(level, Math.min(this.power, FuelGeneratorBlockEntity.GIVEN_PER_TICK), true);
			this.setChangedQuietly();
		}
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		for (BlockPos other : this.reach.makers(level)) {
			if (other.compareTo(this.worldPosition) < 0 && level.getBlockEntity(other) instanceof ResonanceGeneratorBlockEntity) {
				return DeviceStatus.NOT_ALONE;
			}
		}

		long amount = Power.made(level, this.device.rate());
		if (this.capacity() - this.power < amount) {
			return DeviceStatus.POWER_FULL;
		}

		this.made = amount;
		this.power += amount;
		return DeviceStatus.WORKING;
	}

	@Override
	protected float laneProgress(int lane) {
		return 0.0F;
	}

	/** It never finishes anything. */
	@Override
	public float progress() {
		return -1.0F;
	}

	@Override
	protected long value(Value value) {
		return value == Value.IN ? this.made : super.value(value);
	}
}
