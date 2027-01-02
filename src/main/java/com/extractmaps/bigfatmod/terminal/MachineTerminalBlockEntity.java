package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

/** Shows the blueprints of every dispatcher in the network. */
public class MachineTerminalBlockEntity extends NetworkDevice implements MenuProvider, MachineTerminalMenu.Source {
	private static final int POWER_USE = 2;

	public MachineTerminalBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MACHINE_TERMINAL, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public List<DispatcherBlockEntity> dispatchers() {
		Network network = this.network();
		return network == null || !this.isOnline()
			? List.of()
			: network.devices().stream().filter(DispatcherBlockEntity.class::isInstance).map(DispatcherBlockEntity.class::cast).toList();
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new MachineTerminalMenu(containerId, inventory, this);
	}
}
