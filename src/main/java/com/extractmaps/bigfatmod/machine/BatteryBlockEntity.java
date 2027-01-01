package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps power for later. Batteries of one kind on top of each other fill from the bottom, and their screen shows them as one. */
public class BatteryBlockEntity extends DeviceBlockEntity {
	private static final int MAX_HEIGHT = 64;
	/** What goes in and out is shown as the average over this many ticks. */
	private static final int AVERAGE_OVER = 20;

	private final PowerReach reach;
	private long inThisTick;
	private long inSum;
	private long outSum;
	private long inAverage;
	private long outAverage;

	public BatteryBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.reach = new PowerReach(pos);
		if (this.isEndless()) {
			this.power = this.device.capacity();
		}
	}

	private boolean isEndless() {
		return this.device == Device.CREATIVE_BATTERY;
	}

	/** All batteries of this kind that stand on top of each other, from the bottom up. */
	private List<BatteryBlockEntity> column() {
		if (this.level == null) {
			return List.of(this);
		}

		BlockPos pos = this.worldPosition;
		for (int i = 0; i < MAX_HEIGHT && this.isSameKind(pos.below()); i++) {
			pos = pos.below();
		}

		List<BatteryBlockEntity> column = new ArrayList<>();
		while (column.size() < MAX_HEIGHT && this.isSameKind(pos)) {
			column.add((BatteryBlockEntity)this.level.getBlockEntity(pos));
			pos = pos.above();
		}

		return column;
	}

	private boolean isSameKind(BlockPos pos) {
		return this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof BatteryBlockEntity battery && battery.device == this.device;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		super.serverTick(level);
		this.inThisTick = 0;
		if (level.getGameTime() % AVERAGE_OVER == 0) {
			this.inAverage = this.inSum / AVERAGE_OVER;
			this.outAverage = this.outSum / AVERAGE_OVER;
			this.inSum = 0;
			this.outSum = 0;
		}

		if (this.power > 0 && !this.isEndless() && this.isSameKind(this.worldPosition.below())) {
			BatteryBlockEntity below = (BatteryBlockEntity)level.getBlockEntity(this.worldPosition.below());
			long moved = Math.min(this.power, below.device.capacity() - below.power);
			if (moved > 0) {
				this.power -= moved;
				below.power += moved;
				this.setChangedQuietly();
				below.setChangedQuietly();
			}
		}

		int charge = (int)Math.ceilDiv(this.power * BatteryBlock.MAX_CHARGE, this.device.capacity());
		if (charge != this.getBlockState().getValue(BatteryBlock.CHARGE)) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(BatteryBlock.CHARGE, charge), Block.UPDATE_CLIENTS);
			level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
		}
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		if (this.power == 0) {
			return DeviceStatus.IDLE;
		}

		long given = this.reach.give(level, Math.min(this.power, this.device.rate()), false);
		this.outSum += given;
		if (given > 0 && !this.isEndless()) {
			this.power -= given;
			this.setChangedQuietly();
		}

		return given > 0 ? DeviceStatus.WORKING : DeviceStatus.IDLE;
	}

	@Override
	public long insert(long amount) {
		if (this.isEndless()) {
			return 0;
		}

		long moved = super.insert(Math.min(amount, this.device.rate() - this.inThisTick));
		this.inThisTick += moved;
		this.inSum += moved;
		return moved;
	}

	@Override
	protected long value(Value value) {
		return switch (value) {
			case STORED -> this.column().stream().mapToLong(part -> part.power).sum();
			case CAPACITY -> this.column().size() * this.device.capacity();
			case IN -> this.column().stream().mapToLong(part -> part.inAverage).sum();
			case OUT -> this.column().stream().mapToLong(part -> part.outAverage).sum();
			default -> super.value(value);
		};
	}

	@Override
	public Component status() {
		return this.isEndless() ? Component.translatable("gui.bigfatmod.endless_power") : Device.amountText(this.value(Value.STORED), this.value(Value.CAPACITY));
	}

	@Override
	protected float laneProgress(int lane) {
		return 0.0F;
	}

	/** How full it is. */
	@Override
	public float progress() {
		return this.isEndless() ? -1.0F : (float)this.value(Value.STORED) / this.value(Value.CAPACITY);
	}

	/** A battery that is picked up keeps its power. */
	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (this.power > 0 && !this.isEndless()) {
			components.set(ModComponents.POWER, this.power);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		Long stored = components.get(ModComponents.POWER);
		if (stored != null && !this.isEndless()) {
			this.power = Math.clamp(stored, 0, this.device.capacity());
		}
	}
}
