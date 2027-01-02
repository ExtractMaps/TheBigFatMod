package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.crafting.Crafting;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The Nexus terminal, the crafting terminal and the blueprint terminal. */
public class TerminalBlockEntity extends NetworkDevice implements MenuProvider, TerminalHost {
	private static final int POWER_USE = 2;

	/** The slot for a filter card. */
	private final SimpleContainer filter = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			TerminalBlockEntity.this.setChangedQuietly();
		}
	};
	private final BlueprintDesk desk = new BlueprintDesk(this::setChangedQuietly);

	public TerminalBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TERMINAL, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	public NetworkState state() {
		return this.networkState();
	}

	@Override
	public @Nullable Crafting crafting() {
		Network network = this.network();
		return network != null && this.isOnline() ? network.crafting() : null;
	}

	@Override
	public boolean pay() {
		Network network = this.network();
		return network != null && network.usePower(1);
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
		BlockState state = this.getBlockState();
		TerminalKind kind = state.is(ModBlocks.CRAFTING_TERMINAL) ? TerminalKind.CRAFTING : state.is(ModBlocks.BLUEPRINT_TERMINAL) ? TerminalKind.BLUEPRINT : TerminalKind.TERMINAL;
		return new TerminalMenu(kind, containerId, inventory, this, this.filter, -1, this.desk);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.filter);
			Containers.dropContents(this.level, pos, this.desk.papers);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.desk.load(input);
		this.filter.getItems().clear();
		ContainerHelper.loadAllItems(input.childOrEmpty("filter"), this.filter.getItems());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.desk.write(output);
		ContainerHelper.saveAllItems(output.child("filter"), this.filter.getItems());
	}
}
