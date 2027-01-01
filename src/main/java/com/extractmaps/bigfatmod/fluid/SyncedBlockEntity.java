package com.extractmaps.bigfatmod.fluid;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Something with fluid in it that players can see from outside. */
public abstract class SyncedBlockEntity extends BlockEntity {
	private static final int SYNC_INTERVAL = 4;

	private boolean changed;

	protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** What to draw inside the block. */
	public Fluid shownFluid() {
		return Fluids.EMPTY;
	}

	/** How full it looks, from 0 to 1. */
	public float shownFill() {
		return 0.0F;
	}

	/** Saves the block, and tells players about it soon. */
	protected void contentsChanged() {
		this.changed = true;
		this.setChanged();
	}

	/** Fluid moves every tick, which is more often than players need to hear about it. */
	protected void syncTick(ServerLevel level) {
		if (this.changed && (level.getGameTime() + this.worldPosition.asLong()) % SYNC_INTERVAL == 0) {
			this.changed = false;
			level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}
}
