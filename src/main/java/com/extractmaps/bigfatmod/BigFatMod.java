package com.extractmaps.bigfatmod;

import com.extractmaps.bigfatmod.building.Engineer;
import com.extractmaps.bigfatmod.tool.ScannerItem;
import com.extractmaps.bigfatmod.tool.GuideTabletItem;
import com.extractmaps.bigfatmod.tool.RepairMemory;
import com.extractmaps.bigfatmod.tool.BlockTool;
import com.extractmaps.bigfatmod.far.FarMenu;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.far.ChunkAnchorBlockEntity;
import com.extractmaps.bigfatmod.crystal.WaterMixing;
import com.extractmaps.bigfatmod.gen.Meteorites;
import com.extractmaps.bigfatmod.machine.LowPowerWarning;
import com.extractmaps.bigfatmod.network.ChannelRule;
import com.extractmaps.bigfatmod.network.NetworkManager;
import com.extractmaps.bigfatmod.network.NetworkMenu;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.progression.ProgressionTip;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModCreativeTab;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.terminal.MachineTerminalMenu;
import com.extractmaps.bigfatmod.terminal.Orders;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import com.extractmaps.bigfatmod.crafting.MainframeMenu;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public class BigFatMod implements ModInitializer {
	public static final String MOD_ID = "bigfatmod";

	/** The world generation part is still a mod of its own, and has some blocks and items that machines need too. */
	public static final boolean HAS_WORLD_MOD = FabricLoader.getInstance().isModLoaded("bigfatmod_world");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModFluids.init();
		ModBlocks.init();
		ModItems.init();
		ModBlockEntities.init();
		ModRecipes.init();
		ModMenus.init();
		ModCreativeTab.init();
		Meteorites.init();
		WaterMixing.init();
		Power.init();
		ChannelRule.init();
		ChunkAnchorBlockEntity.init();
		StarforgeBlockEntity.init();
		NetworkManager.init();
		ProgressionTip.init();
		BlockTool.init();
		RepairMemory.init();
		GuideTabletItem.init();
		Engineer.init();
		PayloadTypeRegistry.clientboundPlay().register(ScannerItem.Broken.TYPE, ScannerItem.Broken.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ProgressionTip.TYPE, ProgressionTip.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LowPowerWarning.TYPE, LowPowerWarning.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(NetworkMenu.Report.TYPE, NetworkMenu.Report.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TerminalMenu.Update.TYPE, TerminalMenu.Update.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TerminalMenu.Click.TYPE, TerminalMenu.Click.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TerminalMenu.FillGrid.TYPE, TerminalMenu.FillGrid.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Orders.Craftable.TYPE, Orders.Craftable.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Orders.Plan.TYPE, Orders.Plan.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MainframeMenu.Jobs.TYPE, MainframeMenu.Jobs.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MachineTerminalMenu.Lines.TYPE, MachineTerminalMenu.Lines.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Orders.Order.TYPE, Orders.Order.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TerminalMenu.FillDesk.TYPE, TerminalMenu.FillDesk.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MachineTerminalMenu.Swap.TYPE, MachineTerminalMenu.Swap.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ghosts.SetGhost.TYPE, Ghosts.SetGhost.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ghosts.SetNumber.TYPE, Ghosts.SetNumber.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(FarMenu.Lines.TYPE, FarMenu.Lines.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(FarMenu.Written.TYPE, FarMenu.Written.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FarMenu.Written.TYPE, (written, context) -> {
			if (context.player().containerMenu instanceof FarMenu menu && menu.containerId == written.menu()) {
				menu.handle(written);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Orders.Order.TYPE, (order, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == order.menu()) {
				menu.handle(order);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(TerminalMenu.FillDesk.TYPE, (fill, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == fill.menu()) {
				menu.handle(fill);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(MachineTerminalMenu.Swap.TYPE, (swap, context) -> {
			if (context.player().containerMenu instanceof MachineTerminalMenu menu && menu.containerId == swap.menu()) {
				menu.handle(swap);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Ghosts.SetGhost.TYPE, (ghost, context) -> {
			AbstractContainerMenu menu = context.player().containerMenu;
			if (menu instanceof Ghosts.Menu ghosts && menu.containerId == ghost.menu() && menu.stillValid(context.player())) {
				ghosts.setGhost(ghost.slot(), ghost.key().filter(key -> !key.isBlank()).orElse(null));
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Ghosts.SetNumber.TYPE, (number, context) -> {
			AbstractContainerMenu menu = context.player().containerMenu;
			if (menu instanceof Ghosts.Menu ghosts && menu.containerId == number.menu() && menu.stillValid(context.player())) {
				ghosts.setNumber(number.what(), number.number());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(TerminalMenu.Click.TYPE, (click, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == click.menu()) {
				menu.handle(click);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(TerminalMenu.FillGrid.TYPE, (fill, context) -> {
			if (context.player().containerMenu instanceof TerminalMenu menu && menu.containerId == fill.menu()) {
				menu.handle(fill);
			}
		});
	}
}
