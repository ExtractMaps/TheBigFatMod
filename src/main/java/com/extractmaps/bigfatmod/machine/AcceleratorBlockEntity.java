package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Gives the seed blocks and plants that touch it more chances to grow than they get by themselves. */
public class AcceleratorBlockEntity extends DeviceBlockEntity {
	public static final TagKey<Block> ACCELERATED = TagKey.create(Registries.BLOCK, BigFatMod.id("accelerated"));
	/** Ticks between two chances, on average. Without help it is about 1365. */
	private static final int INTERVAL = 200;

	private int helped;

	public AcceleratorBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		this.helped = 0;
		for (Direction side : Direction.values()) {
			if (this.helps(level, this.worldPosition.relative(side))) {
				this.helped++;
			}
		}

		if (this.helped == 0) {
			return DeviceStatus.IDLE;
		} else if (this.power < this.device.rate()) {
			return DeviceStatus.NO_POWER;
		}

		this.power -= this.device.rate();
		this.setChangedQuietly();
		for (Direction side : Direction.values()) {
			BlockPos pos = this.worldPosition.relative(side);
			if (level.getRandom().nextInt(INTERVAL) == 0 && this.helps(level, pos)) {
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}
		}

		return DeviceStatus.WORKING;
	}

	/** A plant that has grown up no longer counts. */
	private boolean helps(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}

		BlockState state = level.getBlockState(pos);
		return state.is(ACCELERATED) && state.isRandomlyTicking();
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
		return switch (value) {
			case IN -> this.deviceStatus() == DeviceStatus.WORKING ? this.device.rate() : 0;
			case AMOUNT -> this.helped;
			default -> super.value(value);
		};
	}
}
