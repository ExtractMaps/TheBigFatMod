package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

/** The Nexus terminal and the crafting terminal. */
public class TerminalBlockEntity extends NetworkDevice implements MenuProvider, TerminalHost {
	private static final int POWER_USE = 2;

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
		return this.getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		TerminalKind kind = this.getBlockState().is(ModBlocks.CRAFTING_TERMINAL) ? TerminalKind.CRAFTING : TerminalKind.TERMINAL;
		return new TerminalMenu(kind, containerId, inventory, this, new SimpleContainer(1), -1);
	}
}
