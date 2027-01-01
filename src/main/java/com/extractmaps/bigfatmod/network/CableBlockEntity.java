package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The anchors on a cable, and the block it is hidden behind. */
public class CableBlockEntity extends BlockEntity {
	private int anchors;
	private @Nullable BlockState cover;

	/** @param anchors a bit for every side that has one */
	public record Fitting(int anchors, @Nullable BlockState cover) {
	}

	public CableBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CABLE, pos, state);
	}

	public boolean isAnchored(Direction side) {
		return (this.anchors >> side.ordinal() & 1) != 0;
	}

	public @Nullable BlockState cover() {
		return this.cover;
	}

	boolean addAnchor(Direction side) {
		if (this.isAnchored(side)) {
			return false;
		}

		this.anchors |= 1 << side.ordinal();
		this.update();
		return true;
	}

	boolean addCover(ItemStack panel) {
		BlockState look = panel.get(ModComponents.COVER);
		if (look == null || this.cover != null) {
			return false;
		}

		this.cover = look;
		this.update();
		return true;
	}

	ItemStack takeOne() {
		ItemStack taken = ItemStack.EMPTY;
		if (this.cover != null) {
			taken = CoverPanelItem.of(this.cover, 1);
			this.cover = null;
		} else if (this.anchors != 0) {
			taken = new ItemStack(ModItems.CABLE_ANCHOR);
			this.anchors &= this.anchors - 1;
		}

		this.update();
		return taken;
	}

	private void update() {
		this.setChanged();
		BlockState state = this.getBlockState();
		boolean fitted = this.anchors != 0 || this.cover != null;
		BlockState joined = ((CableBlock)state.getBlock()).join(state, this.level, this.worldPosition).setValue(CableBlock.FITTED, fitted);
		this.level.setBlock(this.worldPosition, joined, Block.UPDATE_ALL);
		if (!fitted) {
			this.level.removeBlockEntity(this.worldPosition);
		}

		this.level.sendBlockUpdated(this.worldPosition, state, joined, Block.UPDATE_ALL);
		this.level.getLightEngine().checkBlock(this.worldPosition);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			if (this.cover != null) {
				Block.popResource(this.level, pos, CoverPanelItem.of(this.cover, 1));
			}

			if (this.anchors != 0) {
				Block.popResource(this.level, pos, new ItemStack(ModItems.CABLE_ANCHOR, Integer.bitCount(this.anchors)));
			}
		}
	}

	/** What the model needs to know. */
	@Override
	public Object getRenderData() {
		return new Fitting(this.anchors, this.cover);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.anchors = input.getIntOr("anchors", 0);
		this.cover = input.read("cover", BlockState.CODEC).orElse(null);
		if (this.level != null && this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_IMMEDIATE);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("anchors", this.anchors);
		output.storeNullable("cover", BlockState.CODEC, this.cover);
	}
}
