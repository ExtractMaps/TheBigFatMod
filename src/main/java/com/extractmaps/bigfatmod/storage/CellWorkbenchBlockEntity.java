package com.extractmaps.bigfatmod.storage;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the cell that is being set up. */
public class CellWorkbenchBlockEntity extends BlockEntity implements MenuProvider {
	private final CellInventory cell = new CellInventory(this, 1, this::setChanged, this::setChanged);

	public CellWorkbenchBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CELL_WORKBENCH, pos, state);
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new CellWorkbenchMenu(containerId, inventory, this.cell);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.cell);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.cell.load(input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.cell.write(output);
	}
}
