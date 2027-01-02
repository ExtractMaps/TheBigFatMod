package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.CellInventory;
import com.extractmaps.bigfatmod.storage.CellStock;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Empties cells into the network, or fills them from it. Cells that are done move to the slots on the right. */
public class TransferPortBlockEntity extends NetworkDevice implements MenuProvider {
	public static final int INPUTS = 6;
	public static final int SLOTS = 12;
	/** Items or buckets that it moves in a tick. */
	private static final int SPEED = 1024;
	private static final int POWER_USE = 10;

	private final CellInventory cells = new CellInventory(this, SLOTS, this::setChanged, this::setChangedQuietly);
	private boolean fills;

	public TransferPortBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TRANSFER_PORT, pos, state);
	}

	public CellInventory inventory() {
		return this.cells;
	}

	/** Whether it fills cells from the network instead of emptying them. */
	public boolean fills() {
		return this.fills;
	}

	public void turnAround() {
		this.fills = !this.fills;
		this.setChanged();
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		for (int slot = 0; slot < INPUTS; slot++) {
			CellStock cell = this.cells.stock(slot);
			if (cell == null) {
				continue;
			}

			boolean moved = this.fills ? move(network.stock(), cell) : move(cell, network.stock());
			// An emptied cell is done. One with something left waits until the network has room for it.
			if (!moved && (this.fills || cell.amounts().isEmpty())) {
				this.finish(slot);
			}

			if (moved) {
				return;
			}
		}
	}

	private static boolean move(Stock from, Stock to) {
		long left = SPEED;
		for (TransferVariant<?> key : List.copyOf(from.amounts().keySet())) {
			long unit = Keys.unit(key);
			try (Transaction transaction = Transaction.openOuter()) {
				long taken = to.insert(key, Math.min(from.amount(key), left * unit), transaction);
				if (taken > 0 && from.extract(key, taken, transaction) == taken) {
					transaction.commit();
					left -= Math.ceilDiv(taken, unit);
				}
			}

			if (left <= 0) {
				break;
			}
		}

		return left < SPEED;
	}

	private void finish(int slot) {
		for (int out = INPUTS; out < SLOTS; out++) {
			if (this.cells.getItem(out).isEmpty()) {
				this.cells.setItem(out, this.cells.removeItemNoUpdate(slot));
				return;
			}
		}
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new TransferPortMenu(containerId, inventory, this.cells, this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.cells);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.cells.load(input);
		this.fills = input.getBooleanOr("fills", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.cells.write(output);
		output.putBoolean("fills", this.fills);
	}
}
