package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;

/** Takes power from generators, and keeps enough for the network to get through a short power cut. */
public class PowerInletBlockEntity extends NetworkDevice implements PowerHolder, MenuProvider {
	public static final long CAPACITY = 50_000;

	private long power;
	private long received;
	private final OtherMods otherMods = new OtherMods();

	public PowerInletBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.POWER_INLET, pos, state);
	}

	@Override
	public int powerUse() {
		return 0;
	}

	@Override
	public boolean usesChannel() {
		return false;
	}

	@Override
	public Role role() {
		return Role.USES;
	}

	@Override
	public long stored() {
		return this.power;
	}

	@Override
	public long capacity() {
		return CAPACITY;
	}

	@Override
	public long insert(long amount) {
		long moved = Math.clamp(CAPACITY - this.power, 0, amount);
		this.power += moved;
		this.received += moved;
		this.setChangedQuietly();
		return moved;
	}

	/** @return how much there was of it */
	long take(long amount) {
		long moved = Math.min(amount, this.power);
		if (moved > 0) {
			this.power -= moved;
			this.setChangedQuietly();
		}

		return moved;
	}

	/** How much came in since the last call. */
	long takeReceived() {
		long amount = this.received;
		this.received = 0;
		return amount;
	}

	/** One NV is one unit of the energy that other Fabric technology mods use. */
	public EnergyStorage otherMods() {
		return this.otherMods;
	}

	private class OtherMods extends SnapshotParticipant<Long> implements EnergyStorage {
		@Override
		public long insert(long maxAmount, TransactionContext transaction) {
			long moved = Math.clamp(CAPACITY - PowerInletBlockEntity.this.power, 0, maxAmount);
			if (moved > 0) {
				this.updateSnapshots(transaction);
				PowerInletBlockEntity.this.power += moved;
			}

			return moved;
		}

		@Override
		public long extract(long maxAmount, TransactionContext transaction) {
			return 0;
		}

		@Override
		public boolean supportsExtraction() {
			return false;
		}

		@Override
		public long getAmount() {
			return PowerInletBlockEntity.this.power;
		}

		@Override
		public long getCapacity() {
			return CAPACITY;
		}

		@Override
		protected Long createSnapshot() {
			return PowerInletBlockEntity.this.power;
		}

		@Override
		protected void readSnapshot(Long snapshot) {
			PowerInletBlockEntity.this.power = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			PowerInletBlockEntity.this.setChangedQuietly();
		}
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new NetworkMenu(containerId, this.level, this.worldPosition);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.power = Math.clamp(input.getLongOr("power", 0), 0, CAPACITY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong("power", this.power);
	}
}
