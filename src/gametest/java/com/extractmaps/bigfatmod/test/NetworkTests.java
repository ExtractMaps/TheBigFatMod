package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.CoverPanelItem;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkManager;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.NexusCoreBlock;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.network.StockDisplayBlockEntity;
import com.extractmaps.bigfatmod.network.TransferPortBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.CellFilter;
import com.extractmaps.bigfatmod.storage.CellStock;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.terminal.CellChestBlockEntity;
import com.extractmaps.bigfatmod.terminal.ChargedItem;
import com.extractmaps.bigfatmod.terminal.PortableCellItem;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Cables, the core, cells, drives and terminals. */
public class NetworkTests {
	private static final BlockPos INLET = new BlockPos(1, 2, 1);
	private static final BlockPos CABLE = INLET.east();
	private static final BlockPos DRIVE = CABLE.east();
	private static final BlockPos TERMINAL = CABLE.above();
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);

	private static <T extends NetworkDevice> T device(GameTestHelper helper, BlockPos pos, Class<T> type) {
		return helper.getBlockEntity(pos, type);
	}

	/** An inlet full of power, a cable and a drive with one cell, with a terminal on the cable. */
	private static void build(GameTestHelper helper, Item cell) {
		helper.setBlock(INLET, ModBlocks.POWER_INLET);
		device(helper, INLET, PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
		cable(helper, CABLE, ModBlocks.NETWORK_CABLE);
		helper.setBlock(DRIVE, ModBlocks.DRIVE_BAY);
		device(helper, DRIVE, DriveBayBlockEntity.class).inventory().setItem(0, new ItemStack(cell));
		helper.setBlock(TERMINAL, ModBlocks.CRAFTING_TERMINAL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
	}

	/** With its arms, as if a player placed it. */
	private static void cable(GameTestHelper helper, BlockPos pos, Block cable) {
		helper.setBlock(pos, Block.updateFromNeighbourShapes(cable.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos)));
	}

	private static void assertState(GameTestHelper helper, BlockPos pos, NetworkState state) {
		NetworkState now = ((NetworkDevice)helper.getLevel().getBlockEntity(helper.absolutePos(pos))).networkState();
		helper.assertTrue(now == state, pos + " is " + now + ", expected " + state);
	}

	private static Stock stock(GameTestHelper helper) {
		Stock stock = device(helper, DRIVE, DriveBayBlockEntity.class).stock();
		helper.assertTrue(stock != null, "the network has no stock");
		return stock;
	}

	private static long insert(Stock stock, TransferVariant<?> key, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = stock.insert(key, amount, transaction);
			transaction.commit();
			return inserted;
		}
	}

	private static TerminalMenu open(GameTestHelper helper, BlockPos pos, Player player) {
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(pos)));
		TerminalMenu menu = (TerminalMenu)((MenuProvider)helper.getLevel().getBlockEntity(helper.absolutePos(pos))).createMenu(1, player.getInventory(), player);
		menu.broadcastChanges();
		return menu;
	}

	private static void click(TerminalMenu menu, TerminalMenu.Action action, TransferVariant<?> key) {
		menu.handle(new TerminalMenu.Click(menu.containerId, action, Optional.ofNullable(key)));
	}

	private static void assertAmount(GameTestHelper helper, long now, long expected, String what) {
		helper.assertTrue(now == expected, what + ": " + now + ", expected " + expected);
	}

	@GameTest
	public void terminalStoresAndTakes(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(1));
		helper.runAtTickTime(5, () -> {
			assertState(helper, TERMINAL, NetworkState.ONLINE);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			TerminalMenu menu = open(helper, TERMINAL, player);
			menu.setCarried(new ItemStack(Items.COBBLESTONE, 40));
			click(menu, TerminalMenu.Action.RIGHT, null);
			assertAmount(helper, stock(helper).amount(COBBLE), 1, "after storing one");
			click(menu, TerminalMenu.Action.LEFT, null);
			assertAmount(helper, stock(helper).amount(COBBLE), 40, "after storing the rest");
			helper.assertTrue(menu.getCarried().isEmpty(), "the stack is still held");
			click(menu, TerminalMenu.Action.RIGHT, COBBLE);
			assertAmount(helper, menu.getCarried().getCount(), 20, "half a stack");
			click(menu, TerminalMenu.Action.LEFT, null);
			click(menu, TerminalMenu.Action.SHIFT, COBBLE);
			assertAmount(helper, player.getInventory().countItem(Items.COBBLESTONE), 40, "in the inventory");
			assertAmount(helper, stock(helper).amount(COBBLE), 0, "left");
			// Shift-clicking puts it back.
			for (int slot = 0; slot < menu.slots.size(); slot++) {
				if (menu.getSlot(slot).getItem().is(Items.COBBLESTONE)) {
					menu.quickMoveStack(player, slot);
				}
			}

			assertAmount(helper, stock(helper).amount(COBBLE), 40, "after shift-clicking");
			assertAmount(helper, player.getInventory().countItem(Items.COBBLESTONE), 0, "still in the inventory");
			helper.succeed();
		});
	}

	@GameTest
	public void gridCraftsAndRefills(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(1));
		helper.runAtTickTime(5, () -> {
			insert(stock(helper), ItemVariant.of(Items.OAK_PLANKS), 100);
			Player player = helper.makeMockServerPlayerInLevel();
			TerminalMenu menu = open(helper, TERMINAL, player);
			menu.handle(new TerminalMenu.FillGrid(1, Identifier.withDefaultNamespace("crafting_table")));
			menu.broadcastChanges();
			helper.assertTrue(menu.getSlot(0).getItem().is(Items.CRAFTING_TABLE), "the grid makes " + menu.getSlot(0).getItem());
			assertAmount(helper, stock(helper).amount(ItemVariant.of(Items.OAK_PLANKS)), 96, "planks after filling the grid");
			menu.clicked(0, 0, ContainerInput.PICKUP, player);
			assertAmount(helper, menu.getCarried().getCount(), 1, "crafted");
			menu.broadcastChanges();
			assertAmount(helper, stock(helper).amount(ItemVariant.of(Items.OAK_PLANKS)), 92, "planks after the grid refilled");
			menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
			assertAmount(helper, player.getInventory().countItem(Items.CRAFTING_TABLE), 24, "crafted with shift");
			assertAmount(helper, stock(helper).amount(ItemVariant.of(Items.OAK_PLANKS)), 0, "planks left");

			insert(stock(helper), ItemVariant.of(Items.OAK_PLANKS), 10);
			menu.handle(new TerminalMenu.FillGrid(1, Identifier.withDefaultNamespace("crafting_table")));
			menu.removed(player);
			assertAmount(helper, stock(helper).amount(ItemVariant.of(Items.OAK_PLANKS)), 10, "planks after closing");
			player.discard();
			helper.succeed();
		});
	}

	@GameTest
	public void cellsHaveLimitsAndFilters(GameTestHelper helper) {
		CellStock small = CellStock.open(new ItemStack(ModItems.ITEM_CELLS.get(1)));
		assertAmount(helper, insert(small, COBBLE, 10_000), 8192, "a 1k cell took");
		CellStock kinds = CellStock.open(new ItemStack(ModItems.ITEM_CELLS.get(4)));
		List<Item> items = BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).limit(70).toList();
		items.forEach(item -> insert(kinds, ItemVariant.of(item), 1));
		assertAmount(helper, kinds.amounts().size(), CellStock.MAX_KINDS, "kinds");
		assertAmount(helper, insert(small, FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET), 0, "water in an item cell");
		CellStock fluid = CellStock.open(new ItemStack(ModItems.FLUID_CELLS.get(1)));
		assertAmount(helper, insert(fluid, FluidVariant.of(Fluids.WATER), 2000 * FluidConstants.BUCKET), 1024 * FluidConstants.BUCKET, "water in a fluid cell");

		ItemStack only = new ItemStack(ModItems.ITEM_CELLS.get(1));
		only.set(ModComponents.CELL_FILTER, new CellFilter(List.of(COBBLE), false));
		assertAmount(helper, insert(CellStock.open(only), ItemVariant.of(Items.DIRT), 5), 0, "dirt past a filter");
		assertAmount(helper, insert(CellStock.open(only), COBBLE, 5), 5, "cobblestone past a filter");
		ItemStack except = new ItemStack(ModItems.ITEM_CELLS.get(1));
		except.set(ModComponents.CELL_FILTER, new CellFilter(List.of(COBBLE), true));
		assertAmount(helper, insert(CellStock.open(except), COBBLE, 5), 0, "cobblestone past a list of what stays out");
		helper.succeed();
	}

	/** What was stored has to be in the item, and only there. */
	@GameTest
	public void cellsKeepWhatIsInThem(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(1));
		helper.runAtTickTime(5, () -> {
			insert(stock(helper), COBBLE, 500);
			DriveBayBlockEntity drive = device(helper, DRIVE, DriveBayBlockEntity.class);
			ItemStack taken = drive.inventory().removeItem(0, 1);
			assertAmount(helper, taken.getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY).entries().getFirst().amount(), 500, "in the cell that was taken out");
			assertAmount(helper, stock(helper).amount(COBBLE), 0, "left in the network");
			assertAmount(helper, insert(stock(helper), COBBLE, 5), 0, "stored without a cell");
			drive.inventory().setItem(3, taken);
			assertAmount(helper, stock(helper).amount(COBBLE), 500, "after putting it back");

			var registries = helper.getLevel().registryAccess();
			var saved = drive.saveWithFullMetadata(registries);
			DriveBayBlockEntity loaded = (DriveBayBlockEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(drive.getBlockPos(), drive.getBlockState(), saved, registries);
			assertAmount(helper, loaded.inventory().stock(3).amount(COBBLE), 500, "after saving and loading");

			insert(stock(helper), COBBLE, 1);
			helper.destroyBlock(DRIVE);
			List<ItemEntity> dropped = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM, DRIVE, 3.0).stream().filter(item -> item.getItem().is(ModItems.ITEM_CELLS.get(1))).toList();
			assertAmount(helper, dropped.size(), 1, "dropped cells");
			assertAmount(helper, CellStock.open(dropped.getFirst().getItem()).amount(COBBLE), 501, "in the dropped cell");
			dropped.forEach(ItemEntity::discard);
			helper.succeed();
		});
	}

	@GameTest
	public void coloursAnchorsAndLinksKeepCablesApart(GameTestHelper helper) {
		BlockPos red = new BlockPos(3, 2, 3);
		cable(helper, red, ModBlocks.COLORED_CABLES.get(DyeColor.RED));
		cable(helper, red.east(), ModBlocks.COLORED_CABLES.get(DyeColor.BLUE));
		cable(helper, red.west(), ModBlocks.NETWORK_CABLE);
		cable(helper, red.north(), ModBlocks.POWER_LINK);
		helper.assertBlockProperty(red, CableBlock.SIDES.get(Direction.EAST), false);
		helper.assertBlockProperty(red, CableBlock.SIDES.get(Direction.WEST), true);
		helper.assertBlockProperty(red, CableBlock.SIDES.get(Direction.NORTH), true);
		NetworkManager networks = NetworkManager.of(helper.getLevel());
		helper.assertTrue(networks.at(helper.absolutePos(red)) == networks.at(helper.absolutePos(red.west())), "a plain cable does not join a red one");
		helper.assertTrue(networks.at(helper.absolutePos(red)) != networks.at(helper.absolutePos(red.east())), "red and blue are one network");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.CABLE_ANCHOR, 2));
		BlockPos west = helper.absolutePos(red);
		var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(west).add(-0.45, 0, 0), Direction.UP, west, false);
		helper.getLevel().getBlockState(west).useItemOn(player.getMainHandItem(), helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		helper.assertBlockProperty(red, CableBlock.SIDES.get(Direction.WEST), false);
		helper.assertBlockProperty(red.west(), CableBlock.SIDES.get(Direction.EAST), false);
		assertAmount(helper, player.getMainHandItem().getCount(), 1, "anchors left");
		helper.assertTrue(networks.at(helper.absolutePos(red)) != networks.at(helper.absolutePos(red.west())), "an anchor does not split the network");

		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, CoverPanelItem.of(Blocks.BRICKS.defaultBlockState(), 1));
		helper.getLevel().getBlockState(west).useItemOn(player.getMainHandItem(), helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(helper.getBlockState(red).getShape(helper.getLevel(), west).bounds().getXsize() == 1.0, "a covered cable is not a full block");
		helper.destroyBlock(red);
		helper.assertItemEntityPresent(ModItems.CABLE_ANCHOR);
		helper.assertItemEntityPresent(ModItems.COVER_PANEL);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void cablesAndLinksCarryPower(GameTestHelper helper) {
		BlockPos battery = new BlockPos(1, 2, 2);
		helper.setBlock(battery, ModBlocks.CREATIVE_BATTERY);
		cable(helper, battery.east(), ModBlocks.NETWORK_CABLE);
		cable(helper, battery.east(2), ModBlocks.POWER_LINK);
		cable(helper, battery.east(3), ModBlocks.SMART_CABLE);
		helper.setBlock(battery.east(4), ModBlocks.CRUSHER);
		helper.setBlock(battery.east(3).above(), ModBlocks.POWER_INLET);
		// Touches the cable from the side, but the cable next to it has another colour and no connection.
		helper.setBlock(battery.south(3), ModBlocks.CRUSHER);
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(helper.getBlockEntity(battery.east(4), DeviceBlockEntity.class).stored() > 0, "no power came through the cable");
			helper.assertTrue(device(helper, battery.east(3).above(), PowerInletBlockEntity.class).stored() > 0, "no power came into the inlet");
			assertAmount(helper, helper.getBlockEntity(battery.south(3), DeviceBlockEntity.class).stored(), 0, "power in a machine that is not connected");
			NetworkManager networks = NetworkManager.of(helper.getLevel());
			helper.assertTrue(networks.at(helper.absolutePos(battery.east())) != networks.at(helper.absolutePos(battery.east(3))), "a power link joins networks");
			helper.setBlock(battery.east(2), Blocks.AIR);
			helper.runAfterDelay(5, () -> {
				long before = device(helper, battery.east(3).above(), PowerInletBlockEntity.class).stored();
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(device(helper, battery.east(3).above(), PowerInletBlockEntity.class).stored() <= before, "power still comes after the link was taken away");
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 200)
	public void channelsNeedACore(GameTestHelper helper) {
		helper.setBlock(INLET, ModBlocks.POWER_INLET);
		device(helper, INLET, PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
		cable(helper, INLET.above(), ModBlocks.SMART_CABLE);
		// A line of 6 cables with panels on two sides.
		BlockPos line = INLET.above();
		for (int x = 1; x <= 5; x++) {
			cable(helper, line.east(x), ModBlocks.SMART_CABLE);
			helper.setBlock(line.east(x).above(), ModBlocks.STOCK_DISPLAY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
			if (x <= 3) {
				helper.setBlock(line.east(x).south(), ModBlocks.STOCK_DISPLAY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
			}
		}

		helper.runAtTickTime(5, () -> {
			assertState(helper, line.east(1).above(), NetworkState.ONLINE);
			helper.setBlock(line.east(4).south(), ModBlocks.STOCK_DISPLAY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
		});
		helper.runAtTickTime(10, () -> {
			assertState(helper, line.east(1).above(), NetworkState.NEEDS_CORE);
			helper.setBlock(line.west(), ModBlocks.NEXUS_CORE);
		});
		helper.runAtTickTime(15, () -> {
			// The cable next to the core carries 8, and there are 9.
			long online = 0;
			for (int x = 1; x <= 5; x++) {
				online += device(helper, line.east(x).above(), NetworkDevice.class).isOnline() ? 1 : 0;
				online += x < 5 && device(helper, line.east(x).south(), NetworkDevice.class).isOnline() ? 1 : 0;
			}

			assertAmount(helper, online, 8, "displays that are on");
			helper.assertBlockProperty(line, CableBlock.LOAD, 4);
			for (int x = 0; x <= 5; x++) {
				cable(helper, line.east(x), ModBlocks.DENSE_CABLE);
			}
		});
		helper.runAtTickTime(20, () -> {
			for (int x = 1; x <= 5; x++) {
				assertState(helper, line.east(x).above(), NetworkState.ONLINE);
			}

			helper.assertBlockProperty(line, CableBlock.LOAD, 2);
			helper.setBlock(line.east(6), ModBlocks.NEXUS_CORE);
		});
		helper.runAtTickTime(25, () -> {
			assertState(helper, line.east(1).above(), NetworkState.TWO_CORES);
			helper.setBlock(line.east(6), Blocks.AIR);
			helper.setBlock(INLET, Blocks.AIR);
		});
		helper.runAtTickTime(30, () -> {
			assertState(helper, line.east(1).above(), NetworkState.NO_POWER);
			helper.succeed();
		});
	}

	@GameTest
	public void coreCompletesAsACube(GameTestHelper helper) {
		BlockPos corner = new BlockPos(2, 2, 2);
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(2, 2, 2))) {
			helper.setBlock(pos, ModBlocks.NEXUS_CORE);
		}

		helper.setBlock(corner.west(), ModBlocks.POWER_INLET);
		device(helper, corner.west(), PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
		helper.runAtTickTime(5, () -> {
			helper.assertBlockProperty(corner, NexusCoreBlock.COMPLETE, true);
			helper.assertBlockProperty(corner.offset(1, 1, 1), NexusCoreBlock.LIT, true);
			helper.setBlock(corner.offset(2, 2, 2), Blocks.AIR);
		});
		helper.runAtTickTime(10, () -> {
			helper.assertBlockProperty(corner, NexusCoreBlock.COMPLETE, false);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void transferPortMovesBothWays(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(4));
		BlockPos port = CABLE.south();
		helper.setBlock(port, ModBlocks.TRANSFER_PORT);
		ItemStack full = new ItemStack(ModItems.ITEM_CELLS.get(1));
		CellStock cell = CellStock.open(full);
		insert(cell, COBBLE, 5000);
		insert(cell, ItemVariant.of(Items.DIRT), 100);
		cell.save();
		device(helper, port, TransferPortBlockEntity.class).inventory().setItem(0, full);
		helper.runAtTickTime(40, () -> {
			TransferPortBlockEntity entity = device(helper, port, TransferPortBlockEntity.class);
			assertAmount(helper, stock(helper).amount(COBBLE), 5000, "cobblestone in the network");
			ItemStack out = entity.inventory().getItem(TransferPortBlockEntity.INPUTS);
			helper.assertTrue(!out.isEmpty() && CellStock.open(out).amounts().isEmpty(), "the empty cell did not come out");
			entity.turnAround();
			entity.inventory().setItem(1, entity.inventory().removeItem(TransferPortBlockEntity.INPUTS, 1));
		});
		helper.runAtTickTime(80, () -> {
			ItemStack out = device(helper, port, TransferPortBlockEntity.class).inventory().getItem(TransferPortBlockEntity.INPUTS);
			helper.assertTrue(!out.isEmpty(), "the full cell did not come out");
			assertAmount(helper, CellStock.open(out).amount(COBBLE), 5000, "cobblestone in the cell");
			assertAmount(helper, stock(helper).amount(COBBLE), 0, "cobblestone left in the network");
			helper.succeed();
		});
	}

	@GameTest
	public void priorityDecidesWhereThingsGo(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(1));
		BlockPos other = DRIVE.above();
		helper.setBlock(other, ModBlocks.DRIVE_BAY);
		DriveBayBlockEntity second = device(helper, other, DriveBayBlockEntity.class);
		second.inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(1)));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		second.createMenu(1, player.getInventory(), player).clickMenuButton(player, 3);
		helper.runAtTickTime(5, () -> {
			insert(stock(helper), COBBLE, 10);
			assertAmount(helper, second.inventory().stock(0).amount(COBBLE), 10, "in the drive with priority 10");
			helper.succeed();
		});
	}

	@GameTest
	public void displayShowsTakesAndStores(GameTestHelper helper) {
		build(helper, ModItems.ITEM_CELLS.get(1));
		BlockPos pos = CABLE.south();
		helper.setBlock(pos, ModBlocks.STOCK_DISPLAY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
		helper.runAtTickTime(5, () -> {
			insert(stock(helper), COBBLE, 70);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			BlockPos absolute = helper.absolutePos(pos);
			var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(absolute), Direction.SOUTH, absolute, false);
			var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
			player.setItemInHand(hand, new ItemStack(Items.COBBLESTONE, 10));
			helper.getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player, hand, hit);
			StockDisplayBlockEntity display = device(helper, pos, StockDisplayBlockEntity.class);
			assertAmount(helper, display.amount(), 70, "on the display");
			helper.getBlockState(pos).attack(helper.getLevel(), absolute, player);
			assertAmount(helper, stock(helper).amount(COBBLE), 80, "after hitting it with a stack");
			helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player, hit);
			assertAmount(helper, player.getInventory().countItem(Items.COBBLESTONE), 1, "taken out");
			assertAmount(helper, display.amount(), 79, "on the display after taking one");
			helper.succeed();
		});
	}

	@GameTest
	public void cellChestWorksAlone(GameTestHelper helper) {
		helper.setBlock(CABLE, ModBlocks.CELL_CHEST);
		device(helper, CABLE, CellChestBlockEntity.class).inventory().setItem(0, new ItemStack(ModItems.FLUID_CELLS.get(1)));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		TerminalMenu menu = open(helper, CABLE, player);
		menu.setCarried(new ItemStack(Items.WATER_BUCKET));
		click(menu, TerminalMenu.Action.RIGHT, null);
		helper.assertTrue(menu.getCarried().is(Items.BUCKET), "the bucket is now " + menu.getCarried());
		click(menu, TerminalMenu.Action.LEFT, FluidVariant.of(Fluids.WATER));
		helper.assertTrue(menu.getCarried().is(Items.WATER_BUCKET), "the bucket was not filled, it is " + menu.getCarried());
		helper.succeed();
	}

	@GameTest(maxTicks = 600)
	public void portableCellsCharge(GameTestHelper helper) {
		BlockPos charger = new BlockPos(3, 2, 3);
		helper.setBlock(charger, ModBlocks.CHARGER);
		helper.setBlock(charger.east(), ModBlocks.CREATIVE_BATTERY);
		helper.getBlockEntity(charger, DeviceBlockEntity.class).setItem(0, new ItemStack(ModItems.PORTABLE_CELLS.get(1)));
		helper.succeedWhen(() -> {
			ItemStack out = helper.getBlockEntity(charger, DeviceBlockEntity.class).getItem(2);
			helper.assertTrue(ChargedItem.isFull(out), "the cell holds " + ChargedItem.power(out));
		});
	}

	@GameTest
	public void hullTankHoldsMore(GameTestHelper helper) {
		helper.setBlock(CABLE, ModBlocks.HULL_TANK);
		helper.setBlock(CABLE.above(), ModBlocks.TANK);
		helper.assertBlockProperty(CABLE, BlockStateProperties.UP, false);
		var storage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CABLE), Direction.NORTH);
		try (Transaction transaction = Transaction.openOuter()) {
			assertAmount(helper, storage.insert(FluidVariant.of(Fluids.WATER), 100 * FluidConstants.BUCKET, transaction), 32 * FluidConstants.BUCKET, "water in one hull tank");
		}

		helper.succeed();
	}
}
