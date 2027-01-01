package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.registry.ModFluids;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Turns steam into power. It takes a while to get up to speed, and the faster it turns the more it makes. */
public class SteamTurbineBlockEntity extends DeviceBlockEntity {
	/** At full speed, in millibuckets a tick. One lit firebox makes this much. */
	public static final int STEAM_PER_TICK = 20;
	public static final long TANK_SIZE = 4 * FluidConstants.BUCKET;
	/** Ticks from standing still to full speed. */
	public static final int SPIN_UP = 200;

	private final FluidTank steam = new FluidTank(TANK_SIZE, fluid -> fluid == ModFluids.STEAM, this::setChangedQuietly);
	private final PowerReach reach;
	/** From 0 to {@link #SPIN_UP}. */
	private int speed;
	private long made;

	public SteamTurbineBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.reach = new PowerReach(pos);
	}

	public FluidTank steam() {
		return this.steam;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		this.made = 0;
		int before = this.speed;
		super.serverTick(level);
		if (this.deviceStatus() != DeviceStatus.WORKING) {
			this.speed = Math.max(0, before - 1);
		}

		if (this.power > 0) {
			this.power -= this.reach.give(level, Math.min(this.power, FuelGeneratorBlockEntity.GIVEN_PER_TICK), true);
			this.setChangedQuietly();
		}
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		int next = Math.min(SPIN_UP, this.speed + 1);
		long amount = Power.made(level, this.device.rate() * next / SPIN_UP);
		if (this.capacity() - this.power < amount) {
			return DeviceStatus.POWER_FULL;
		}

		long use = STEAM_PER_TICK * FluidTank.MILLIBUCKET * next / SPIN_UP;
		if (this.steam.amount < use) {
			return DeviceStatus.NO_STEAM;
		}

		this.steam.use(use);
		this.speed = next;
		this.made = amount;
		this.power += amount;
		return DeviceStatus.WORKING;
	}

	@Override
	protected float laneProgress(int lane) {
		return (float)this.speed / SPIN_UP;
	}

	/** A turbine never finishes anything. */
	@Override
	public float progress() {
		return -1.0F;
	}

	@Override
	protected long value(Value value) {
		return switch (value) {
			case IN -> this.made;
			case FLUID -> this.steam.amount / FluidTank.MILLIBUCKET;
			default -> super.value(value);
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.steam.readValue(input.childOrEmpty("steam"));
		this.speed = input.getIntOr("speed", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.steam.writeValue(output.child("steam"));
		output.putInt("speed", this.speed);
	}
}
