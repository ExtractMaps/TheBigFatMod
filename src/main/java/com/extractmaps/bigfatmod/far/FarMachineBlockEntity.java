package com.extractmaps.bigfatmod.far;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class FarMachineBlockEntity extends BlockEntity implements MenuProvider, FarHost {
	protected final FarKind kind;
	protected final SimpleContainer slots;

	protected FarMachineBlockEntity(FarKind kind, BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.kind = kind;
		this.slots = new SimpleContainer(kind.slots()) {
			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return kind.accepts(slot, stack);
			}

			@Override
			public void setChanged() {
				super.setChanged();
				FarMachineBlockEntity.this.setChangedQuietly();
			}
		};
	}

	protected abstract void serverTick(ServerLevel level);

	/** The quality of life mod finds this by name. */
	public abstract Component status();

	protected final void setChangedQuietly() {
		if (this.level != null) {
			this.level.blockEntityChanged(this.worldPosition);
		}
	}

	protected final void setLit(boolean lit) {
		if (this.getBlockState().getValue(FarMachineBlock.LIT) != lit) {
			this.level.setBlock(this.worldPosition, this.getBlockState().setValue(FarMachineBlock.LIT, lit), Block.UPDATE_ALL);
		}
	}

	@Override
	public Container container() {
		return this.slots;
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new FarMenu(this.kind, containerId, inventory, this, -1);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.slots);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.slots.getItems().clear();
		ContainerHelper.loadAllItems(input, this.slots.getItems());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.slots.getItems());
	}
}
