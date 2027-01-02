package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.CellInventory;
import com.extractmaps.bigfatmod.storage.CellStock;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds ten cells. */
public class DriveBayBlockEntity extends NetworkDevice implements MenuProvider {
	public static final int SLOTS = 10;
	public static final int MAX_PRIORITY = 99;
	private static final int POWER_USE = 5;
	/** What the light of a cell shows, as digits that are sent to players. */
	public static final int NO_CELL = 0;
	public static final int HAS_ROOM = 1;
	public static final int NEARLY_FULL = 2;
	public static final int FULL = 3;
	private static final int STATES = 4;
	private static final float NEARLY = 0.75F;

	private final CellInventory cells = new CellInventory(this, SLOTS, this::swapped, this::setChangedQuietly);
	private int priority;
	private int lights;

	public DriveBayBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DRIVE_BAY, pos, state);
	}

	private void swapped() {
		this.setChanged();
		this.cellsChanged();
	}

	public CellInventory inventory() {
		return this.cells;
	}

	public int priority() {
		return this.priority;
	}

	void setPriority(int priority) {
		this.priority = Math.clamp(priority, -MAX_PRIORITY, MAX_PRIORITY);
		this.swapped();
	}

	@Override
	public int powerUse() {
		int use = POWER_USE;
		for (int slot = 0; slot < SLOTS; slot++) {
			use += this.cells.stock(slot) == null ? 0 : 1;
		}

		return use;
	}

	@Override
	protected List<NetworkStock.Source> cells() {
		List<NetworkStock.Source> sources = new ArrayList<>();
		for (int slot = 0; slot < SLOTS; slot++) {
			CellStock cell = this.cells.stock(slot);
			if (cell != null) {
				sources.add(new NetworkStock.Source(cell, this.priority));
			}
		}

		return sources;
	}

	@Override
	protected void slowTick(ServerLevel level) {
		int now = 0;
		for (int slot = SLOTS - 1; slot >= 0; slot--) {
			CellStock cell = this.cells.stock(slot);
			now = now * STATES + (cell == null ? NO_CELL : cell.fill() >= 1.0F ? FULL : cell.fill() >= NEARLY ? NEARLY_FULL : HAS_ROOM);
		}

		if (now != this.lights) {
			this.lights = now;
			level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** The light of every cell. What the model needs to know. */
	@Override
	public @Nullable Object getRenderData() {
		return this.lights;
	}

	public static int light(int lights, int slot) {
		return lights >> slot * 2 & STATES - 1;
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new DriveBayMenu(containerId, inventory, this.cells, this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.cells);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Players only get the lights. What is in the cells can be a lot. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("lights", this.lights);
		return tag;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.cells.load(input);
		this.priority = input.getIntOr("priority", 0);
		this.lights = input.getIntOr("lights", 0);
		if (this.level != null && this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_IMMEDIATE);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.cells.write(output);
		output.putInt("priority", this.priority);
		output.putInt("lights", this.lights);
	}
}
