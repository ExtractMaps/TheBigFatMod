package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class WaterWheelBlockEntity extends RotationBlockEntity {
	public static final float SPEED = 16.0F;
	public static final int POWER = 16;
	/** Water changes slowly, and the blocks at the corners of the wheel do not tell it when they change. */
	private static final int CHECK_INTERVAL = 10;
	/** Less push than this means that the water on both sides cancels out. */
	private static final double MIN_PUSH = 0.1;

	/** 1 or -1 for the way the water turns the wheel, and 0 when it does not. */
	private int direction;
	private boolean blocked;

	public WaterWheelBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WATER_WHEEL, pos, state);
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + this.worldPosition.asLong()) % CHECK_INTERVAL != 0) {
			return;
		}

		int before = this.direction;
		this.checkWater(level);
		if (this.direction != before) {
			this.updateNetwork();
			this.setChanged();
		}
	}

	private void checkWater(ServerLevel level) {
		Direction.Axis axis = this.getBlockState().getValue(WaterWheelBlock.AXIS);
		double push = 0.0;
		boolean somethingInTheWay = false;
		for (int up = -1; up <= 1; up++) {
			for (int side = -1; side <= 1; side++) {
				if (up == 0 && side == 0) {
					continue;
				}

				BlockPos pos = axis == Direction.Axis.X ? this.worldPosition.offset(0, up, side) : this.worldPosition.offset(side, up, 0);
				if (!level.isLoaded(pos)) {
					// Part of the wheel is outside the loaded world, so it keeps doing what it did.
					return;
				}

				BlockState state = level.getBlockState(pos);
				somethingInTheWay |= !state.getCollisionShape(level, pos).isEmpty();
				FluidState fluid = state.getFluidState();
				if (fluid.is(FluidTags.WATER)) {
					Vec3 flow = fluid.isFalling() ? new Vec3(0.0, -1.0, 0.0) : fluid.getFlow(level, pos);
					// How much the flow turns the wheel, counted the same way as the angle of its axis.
					push += axis == Direction.Axis.X ? up * flow.z - side * flow.y : side * flow.y - up * flow.x;
				}
			}
		}

		this.blocked = somethingInTheWay;
		this.direction = somethingInTheWay || Math.abs(push) < MIN_PUSH ? 0 : push > 0.0 ? 1 : -1;
	}

	Component status() {
		if (this.blocked) {
			return Component.translatable("message.bigfatmod.water_wheel.blocked");
		} else if (this.isOverloaded()) {
			return Component.translatable("gui.bigfatmod.overloaded.hint");
		} else if (this.direction == 0) {
			return Component.translatable("message.bigfatmod.water_wheel.no_flow");
		}

		return Component.translatable("gui.bigfatmod.turning", Math.round(Math.abs(this.speed())));
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == this.getBlockState().getValue(WaterWheelBlock.AXIS);
	}

	@Override
	public float drivenSpeed() {
		return this.direction * SPEED;
	}

	@Override
	public int powerProvided() {
		return this.direction != 0 ? POWER : 0;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.direction = input.getIntOr("direction", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("direction", this.direction);
	}
}
