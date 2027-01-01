package com.extractmaps.bigfatmod.rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

/**
 * A block that is part of a rotation network. {@link RotationNetworks} decides the speed of the whole network;
 * subclasses only say where they connect, and what they give or use.
 */
public abstract class RotationBlockEntity extends BlockEntity {
	private static final float DEGREES_PER_TICK_AT_1_RPM = 360.0F / (60 * 20);

	private float speed;
	private float angleOffset;
	private boolean overloaded;

	protected RotationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Whether rotation passes through the given side of this block. */
	public abstract boolean connectsTo(Direction side);

	/** Speed in RPM that this block drives its network at, or 0 when it is not driving. Negative turns the other way. */
	public float drivenSpeed() {
		return 0.0F;
	}

	/** Power this block currently gives to its network. */
	public int powerProvided() {
		return 0;
	}

	/** Power this block uses from its network. */
	public int powerUsed() {
		return 0;
	}

	/** Current speed in RPM, negative when turning the other way. Zero when nothing drives the network, or when it is overloaded. */
	public final float speed() {
		return this.speed;
	}

	/** True when the network is driven, but uses more power than it is given. */
	public final boolean isOverloaded() {
		return this.overloaded;
	}

	/** Angle in degrees around the block's axis. Connected blocks always agree on it. */
	public final float angle(double gameTime) {
		return (float)((this.angleOffset + gameTime * this.speed * DEGREES_PER_TICK_AT_1_RPM) % 360.0);
	}

	final float angleOffset() {
		return this.angleOffset;
	}

	/** Offset that makes the block keep its current angle when it changes to the new speed. */
	final float offsetFor(float newSpeed, long gameTime) {
		if (newSpeed == this.speed) {
			return this.angleOffset;
		}

		return (float)((this.angle(gameTime) - (double)gameTime * newSpeed * DEGREES_PER_TICK_AT_1_RPM) % 360.0);
	}

	final void applyRotation(float newSpeed, float newOffset, boolean newOverloaded) {
		if (newSpeed != this.speed || newOffset != this.angleOffset || newOverloaded != this.overloaded) {
			this.speed = newSpeed;
			this.angleOffset = newOffset;
			this.overloaded = newOverloaded;
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	protected final void updateNetwork() {
		if (this.level instanceof ServerLevel serverLevel) {
			RotationNetworks.markChanged(serverLevel, this.worldPosition);
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		boolean changed = state != this.getBlockState();
		super.setBlockState(state);
		if (changed && this.level instanceof ServerLevel serverLevel) {
			// The block may have turned, so both the old and the new neighbours need another look.
			RotationNetworks.markChanged(serverLevel, this.worldPosition);
			RotationNetworks.markNeighborsChanged(serverLevel, this.worldPosition);
		}
	}

	// The rotation is only sent to players and never saved: it is worked out again when the world loads.

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = this.saveCustomOnly(registries);
		tag.putFloat("speed", this.speed);
		tag.putFloat("angle_offset", this.angleOffset);
		tag.putBoolean("overloaded", this.overloaded);
		return tag;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.speed = input.getFloatOr("speed", 0.0F);
		this.angleOffset = input.getFloatOr("angle_offset", 0.0F);
		this.overloaded = input.getBooleanOr("overloaded", false);
	}
}
