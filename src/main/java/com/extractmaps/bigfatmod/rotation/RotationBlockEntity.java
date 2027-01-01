package com.extractmaps.bigfatmod.rotation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
	private boolean jammed;
	private int networkProvided;
	private int networkUsed;

	protected RotationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Whether rotation passes through the given side of this block. */
	public abstract boolean connectsTo(Direction side);

	/** Every place this block passes rotation on to. */
	public List<Link> links() {
		List<Link> links = new ArrayList<>();
		for (Direction side : Direction.values()) {
			if (this.connectsTo(side)) {
				links.add(new Link(this.worldPosition.relative(side), 1.0F, 0.0F, null));
			}
		}

		return links;
	}

	/** Speed in RPM that this block drives its network at, or 0 when it is not driving. Negative turns the other way. */
	public float drivenSpeed() {
		return 0.0F;
	}

	/** Power this block currently gives to its network. */
	public int powerProvided() {
		return 0;
	}

	/** Power this block uses when it turns as fast as the source. Cogs that make it faster make it use more. */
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

	/** True when cogs in the network work against each other, or would turn something faster than the limit. */
	public final boolean isJammed() {
		return this.jammed;
	}

	/** How much of the power in the network is used, where 1 is all of it. */
	protected final float load() {
		return this.networkProvided == 0 ? 0.0F : (float)this.networkUsed / this.networkProvided;
	}

	/** One line for the player: how fast this turns and how much power is left, or why it stands still. */
	public Component status() {
		if (this.jammed) {
			return Component.translatable("gui.bigfatmod.jammed.hint");
		} else if (this.overloaded) {
			return Component.translatable("message.bigfatmod.overloaded", this.networkUsed, this.networkProvided);
		} else if (this.speed == 0.0F) {
			return Component.translatable("gui.bigfatmod.not_turning");
		}

		return Component.translatable("message.bigfatmod.turning", Math.round(Math.abs(this.speed)), this.networkUsed, this.networkProvided);
	}

	/** Angle in degrees around the block's axis. Connected blocks always agree on it. */
	public final float angle(double gameTime) {
		return (float)((this.angleOffset + gameTime * this.speed * DEGREES_PER_TICK_AT_1_RPM) % 360.0);
	}

	/** Offset that makes the block keep its current angle when it changes to the new speed. */
	final float offsetFor(float newSpeed, long gameTime) {
		if (newSpeed == this.speed) {
			return this.angleOffset;
		}

		return (float)((this.angle(gameTime) - (double)gameTime * newSpeed * DEGREES_PER_TICK_AT_1_RPM) % 360.0);
	}

	final void applyRotation(float newSpeed, float newOffset, RotationNetworks.Totals totals) {
		this.networkProvided = totals.provided();
		this.networkUsed = totals.used();
		if (newSpeed != this.speed || newOffset != this.angleOffset || totals.overloaded() != this.overloaded || totals.jammed() != this.jammed) {
			this.speed = newSpeed;
			this.angleOffset = newOffset;
			this.overloaded = totals.overloaded();
			this.jammed = totals.jammed();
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
		boolean changed = state != this.getBlockState() && this.level instanceof ServerLevel;
		if (changed) {
			// The block may turn or switch off, so what it was connected to needs another look.
			RotationNetworks.markLinksChanged((ServerLevel)this.level, this);
		}

		super.setBlockState(state);
		if (changed) {
			RotationNetworks.markChanged((ServerLevel)this.level, this.worldPosition);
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
		tag.putBoolean("jammed", this.jammed);
		return tag;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.speed = input.getFloatOr("speed", 0.0F);
		this.angleOffset = input.getFloatOr("angle_offset", 0.0F);
		this.overloaded = input.getBooleanOr("overloaded", false);
		this.jammed = input.getBooleanOr("jammed", false);
	}
}
