package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds the sap. Hoppers and hatches can take it out. */
public class TapperBlockEntity extends BlockEntity implements Container {
	public static final int TICKS_PER_SAP = 600;
	public static final int CAPACITY = 16;

	private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	private int time;

	public TapperBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TAPPER, pos, state);
	}

	void serverTick(ServerLevel level) {
		int count = this.items.getFirst().getCount();
		if (count < CAPACITY && ++this.time >= TICKS_PER_SAP) {
			this.time = 0;
			this.items.set(0, new ItemStack(ModItems.SAP, count + 1));
			this.setChanged();
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		int filling = Mth.ceil(this.items.getFirst().getCount() * 3.0F / CAPACITY);
		if (this.level != null && !this.isRemoved() && this.getBlockState().getValue(TapperBlock.FILLING) != filling) {
			this.level.setBlock(this.worldPosition, this.getBlockState().setValue(TapperBlock.FILLING, filling), Block.UPDATE_ALL);
		}
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return this.items.getFirst().isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
		this.setChanged();
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.items.set(slot, stack);
		this.setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		this.items.clear();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
		this.time = input.getIntOr("time", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("time", this.time);
	}
}
