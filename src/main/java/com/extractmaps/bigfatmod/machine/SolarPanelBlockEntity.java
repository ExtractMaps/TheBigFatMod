package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerReach;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.state.BlockState;

/** Makes power from sunlight. One panel of every group does the work for all of them, so that a large field costs the server no more than a small one. */
public class SolarPanelBlockEntity extends DeviceBlockEntity {
	public static final int MAX_PANELS = 256;
	private static final int SEARCH_INTERVAL = 20;
	/** Longer than the interval, so that the others only look for a new leader once theirs is gone. */
	private static final int FOLLOW_TICKS = 50;

	private final PowerReach reach;
	private BlockPos leader;
	private long followUntil = Long.MIN_VALUE;
	private long nextSearch = Long.MIN_VALUE;
	private int panels = 1;
	/** How much light all panels get together, where a panel in full sun counts as one. */
	private float light;
	private long made;

	public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.leader = pos;
		this.reach = new PowerReach(pos);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		long now = level.getGameTime();
		if (this.leads()) {
			if (now >= this.nextSearch || now < this.nextSearch - SEARCH_INTERVAL) {
				this.nextSearch = now + SEARCH_INTERVAL;
				this.gather(level);
			}
		} else if (now >= this.followUntil || this.leaderEntity() == this) {
			this.leader = this.worldPosition;
			this.nextSearch = now;
			return;
		}

		SolarPanelBlockEntity working = this.leaderEntity();
		if (working != this) {
			if (this.power > 0) {
				this.power -= working.insert(this.power);
				this.setChangedQuietly();
			}

			return;
		}

		this.made = 0;
		super.serverTick(level);
		if (this.power > 0) {
			this.power -= this.reach.give(level, Math.min(this.power, Math.max(FuelGeneratorBlockEntity.GIVEN_PER_TICK, this.made)), true);
			this.setChangedQuietly();
		}
	}

	private boolean leads() {
		return this.leader.equals(this.worldPosition);
	}

	/** The panel that does the work, or this one while the other is gone. */
	private SolarPanelBlockEntity leaderEntity() {
		if (!this.leads() && this.level != null && this.level.isLoaded(this.leader) && this.level.getBlockEntity(this.leader) instanceof SolarPanelBlockEntity other && other.leads()) {
			return other;
		}

		return this;
	}

	/** Finds all joined panels, and lets the first of them lead. */
	private void gather(ServerLevel level) {
		Set<BlockPos> found = new HashSet<>(Set.of(this.worldPosition));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(found);
		BlockPos first = this.worldPosition;
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos next = pos.relative(side);
				if (found.size() < MAX_PANELS && !found.contains(next) && level.isLoaded(next) && level.getBlockEntity(next) instanceof SolarPanelBlockEntity) {
					found.add(next);
					open.add(next);
					first = next.compareTo(first) < 0 ? next : first;
				}
			}
		}

		float sun = sun(level, this.worldPosition);
		float sum = 0.0F;
		long until = level.getGameTime() + FOLLOW_TICKS;
		for (BlockPos pos : found) {
			sum += sun * level.getEffectiveSkyBrightness(pos.above()) / 15.0F;
			if (level.getBlockEntity(pos) instanceof SolarPanelBlockEntity panel) {
				panel.leader = first;
				panel.followUntil = until;
			}
		}

		if (level.getBlockEntity(first) instanceof SolarPanelBlockEntity working) {
			working.panels = found.size();
			working.light = sum;
		}
	}

	/** From 0 at night to 1 at noon, in the same way as for a daylight detector. */
	private static float sun(ServerLevel level, BlockPos pos) {
		float angle = level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos) * Mth.DEG_TO_RAD;
		float noon = angle < Mth.PI ? 0.0F : Mth.TWO_PI;
		return Math.max(0.0F, Mth.cos(angle + (noon - angle) * 0.2F));
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		long amount = Power.made(level, Math.round(this.device.rate() * this.light));
		if (amount == 0) {
			return DeviceStatus.NO_SUN;
		} else if (this.capacity() - this.power < amount) {
			return DeviceStatus.POWER_FULL;
		}

		this.made = amount;
		this.power += amount;
		return DeviceStatus.WORKING;
	}

	@Override
	public long stored() {
		return this.leaderEntity().power;
	}

	@Override
	public long capacity() {
		return this.device.capacity() * this.leaderEntity().panels;
	}

	@Override
	public long insert(long amount) {
		long moved = Math.clamp(this.capacity() - this.power, 0, amount);
		this.power += moved;
		return moved;
	}

	@Override
	public DeviceStatus deviceStatus() {
		SolarPanelBlockEntity working = this.leaderEntity();
		return working == this ? super.deviceStatus() : working.deviceStatus();
	}

	@Override
	protected float laneProgress(int lane) {
		return Math.min(1.0F, this.light / this.panels);
	}

	/** A panel never finishes anything. */
	@Override
	public float progress() {
		return -1.0F;
	}

	/** Every panel shows the numbers of the whole group. */
	@Override
	protected long value(Value value) {
		SolarPanelBlockEntity working = this.leaderEntity();
		if (working != this) {
			return working.value(value);
		}

		return switch (value) {
			case IN -> this.made;
			case AMOUNT -> this.panels;
			default -> super.value(value);
		};
	}
}
