package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.CellInventory;
import com.extractmaps.bigfatmod.storage.CellStock;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One cell with a terminal of its own. That works anywhere, and in a network the cell counts as well. */
public class CellChestBlockEntity extends NetworkDevice implements MenuProvider {
	private static final int POWER_USE = 3;

	private final CellInventory cell = new CellInventory(this, 1, this::swapped, this::setChangedQuietly);

	/** Not the block itself, because a network asks that for what the whole network has. */
	private final TerminalHost host = new TerminalHost() {
		@Override
		public @Nullable Stock stock() {
			return CellChestBlockEntity.this.cell.stock(0);
		}

		@Override
		public NetworkState state() {
			return NetworkState.ONLINE;
		}

		@Override
		public boolean pay() {
			return true;
		}

		@Override
		public boolean stillValid(Player player) {
			return Container.stillValidBlockEntity(CellChestBlockEntity.this, player);
		}
	};

	public CellChestBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CELL_CHEST, pos, state);
	}

	private void swapped() {
		this.setChanged();
		this.cellsChanged();
	}

	public CellInventory inventory() {
		return this.cell;
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected List<NetworkStock.Source> cells() {
		CellStock stock = this.cell.stock(0);
		return stock == null ? List.of() : List.of(new NetworkStock.Source(stock, 0));
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new TerminalMenu(TerminalKind.CHEST, containerId, inventory, this.host, this.cell, -1);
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
