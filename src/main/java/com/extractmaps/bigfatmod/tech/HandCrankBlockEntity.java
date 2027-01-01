package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class HandCrankBlockEntity extends RotationBlockEntity {
	public static final float SPEED = 32.0F;
	public static final int POWER = 8;
	/** A held use button repeats every 4 ticks, so this bridges the gaps without running on after letting go. */
	private static final int TICKS_PER_TURN = 8;

	private int ticksLeft;

	public HandCrankBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HAND_CRANK, pos, state);
	}

	public void turn() {
		boolean wasStill = this.ticksLeft == 0;
		this.ticksLeft = TICKS_PER_TURN;
		if (wasStill) {
			this.updateNetwork();
		}
	}

	void serverTick() {
		if (this.ticksLeft > 0 && --this.ticksLeft == 0) {
			this.updateNetwork();
		}
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side == this.getBlockState().getValue(HandCrankBlock.FACING).getOpposite();
	}

	@Override
	public float drivenSpeed() {
		return this.ticksLeft > 0 ? SPEED : 0.0F;
	}

	@Override
	public int powerProvided() {
		return this.ticksLeft > 0 ? POWER : 0;
	}
}
