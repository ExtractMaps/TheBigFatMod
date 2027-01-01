package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.CraftingPlan;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.crafting.MainframeBlock;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
import com.extractmaps.bigfatmod.logistics.LevelSensorBlock;
import com.extractmaps.bigfatmod.logistics.LogisticsBlockEntity;
import com.extractmaps.bigfatmod.logistics.LogisticsMenu;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkManager;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** What moves things in and out of a network, and autocrafting. */
public class LogisticsTests {
	private static final BlockPos INLET = new BlockPos(3, 2, 0);
	private static final BlockPos DRIVE = new BlockPos(4, 2, 1);
	/** In the middle of a row of cable from 1 to 5. */
	private static final BlockPos CABLE = new BlockPos(3, 2, 3);
	private static final BlockPos DEVICE = CABLE.west();
	private static final BlockPos TARGET = DEVICE.west();

	private static void build(GameTestHelper helper) {
		helper.setBlock(INLET, ModBlocks.POWER_INLET);
		helper.getBlockEntity(INLET, PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
		helper.setBlock(DRIVE, ModBlocks.DRIVE_BAY);
		helper.getBlockEntity(DRIVE, DriveBayBlockEntity.class).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(4)));
		for (int z = 1; z <= 5; z++) {
			cable(helper, new BlockPos(3, 2, z), ModBlocks.NETWORK_CABLE);
		}
	}

	private static void cable(GameTestHelper helper, BlockPos pos, Block cable) {
		helper.setBlock(pos, Block.updateFromNeighbourShapes(cable.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos)));
	}

	/** On the west side of the cable, working on the block further west. */
	private static LogisticsMenu arm(GameTestHelper helper, Block block) {
		return arm(helper, block, DEVICE);
	}

	private static LogisticsMenu arm(GameTestHelper helper, Block block, BlockPos pos) {
		helper.setBlock(pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
		return menu(helper, pos);
	}

	private static LogisticsMenu menu(GameTestHelper helper, BlockPos pos) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(pos)));
		return (LogisticsMenu)helper.getBlockEntity(pos, LogisticsBlockEntity.class).createMenu(1, player.getInventory(), player);
	}

	private static void list(LogisticsMenu menu, int index, ItemLike item) {
		for (int slot = 0; slot < menu.slots.size(); slot++) {
			if (menu.listIndex(slot) == index) {
				menu.setGhost(slot, ItemVariant.of(item));
				return;
			}
		}

		throw new IllegalStateException("no place " + index + " in the list");
	}

	private static void card(LogisticsMenu menu, Card card) {
		for (int slot = 0; slot < menu.kind().cardSlots(); slot++) {
			if (!menu.getSlot(slot).hasItem()) {
				helperAssert(menu.getSlot(slot).mayPlace(new ItemStack(card.item())), card + " does not go into " + menu.kind());
				menu.getSlot(slot).set(new ItemStack(card.item()));
				return;
			}
		}
	}

	private static void helperAssert(boolean fine, String what) {
		if (!fine) {
			throw new IllegalStateException(what);
		}
	}

	private static Network network(GameTestHelper helper) {
		return helper.getBlockEntity(DRIVE, DriveBayBlockEntity.class).network();
	}

	private static Stock stock(GameTestHelper helper) {
		return helper.getBlockEntity(DRIVE, DriveBayBlockEntity.class).stock();
	}

	private static long stored(GameTestHelper helper, ItemLike item) {
		return stock(helper).amount(ItemVariant.of(item));
	}

	private static void store(GameTestHelper helper, ItemLike item, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			stock(helper).insert(ItemVariant.of(item), amount, transaction);
			transaction.commit();
		}
	}

	private static Container chest(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		helper.setBlock(pos, Blocks.CHEST);
		Container chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		for (int i = 0; i < stacks.length; i++) {
			chest.setItem(i, stacks[i]);
		}

		return chest;
	}

	private static void assertAmount(GameTestHelper helper, long now, long expected, String what) {
		helper.assertTrue(now == expected, what + ": " + now + ", expected " + expected);
	}

	@GameTest(maxTicks = 200)
	public void importerTakesOnlyWhatIsListed(GameTestHelper helper) {
		build(helper);
		Container chest = chest(helper, TARGET, new ItemStack(Items.COBBLESTONE, 20), new ItemStack(Items.DIRT, 20));
		list(arm(helper, ModBlocks.IMPORTER), 0, Items.DIRT);
		helper.succeedWhen(() -> {
			assertAmount(helper, stored(helper, Items.DIRT), 20, "dirt in the network");
			assertAmount(helper, chest.countItem(Items.COBBLESTONE), 20, "cobblestone left alone");
		});
	}

	@GameTest(maxTicks = 200)
	public void importerWithInvertAndRedstone(GameTestHelper helper) {
		build(helper);
		Container chest = chest(helper, TARGET, new ItemStack(Items.COBBLESTONE, 20), new ItemStack(Items.DIRT, 20));
		LogisticsMenu menu = arm(helper, ModBlocks.IMPORTER);
		list(menu, 0, Items.DIRT);
		card(menu, Card.INVERT);
		card(menu, Card.REDSTONE);
		menu.clickMenuButton(helper.makeMockPlayer(GameType.SURVIVAL), LogisticsMenu.BUTTON_MODE);
		helper.runAtTickTime(60, () -> {
			assertAmount(helper, stored(helper, Items.COBBLESTONE), 0, "taken without a signal");
			helper.setBlock(DEVICE.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(140, () -> {
			assertAmount(helper, stored(helper, Items.COBBLESTONE), 20, "cobblestone with a signal");
			assertAmount(helper, chest.countItem(Items.DIRT), 20, "dirt left alone");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void exporterFillsAChest(GameTestHelper helper) {
		build(helper);
		Container chest = chest(helper, TARGET);
		list(arm(helper, ModBlocks.EXPORTER), 0, Items.DIRT);
		helper.runAtTickTime(5, () -> {
			store(helper, Items.DIRT, 30);
			store(helper, Items.COBBLESTONE, 30);
		});
		helper.runAtTickTime(150, () -> {
			assertAmount(helper, chest.countItem(Items.DIRT), 30, "dirt in the chest");
			assertAmount(helper, stored(helper, Items.COBBLESTONE), 30, "cobblestone left in the network");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void storageLinkShowsAChest(GameTestHelper helper) {
		build(helper);
		Container chest = chest(helper, TARGET, new ItemStack(Items.DIRT, 50));
		LogisticsMenu menu = arm(helper, ModBlocks.STORAGE_LINK);
		menu.setNumber(LogisticsMenu.PRIORITY, 10);
		helper.runAtTickTime(60, () -> {
			assertAmount(helper, stored(helper, Items.DIRT), 50, "dirt seen through the link");
			store(helper, Items.COBBLESTONE, 12);
			assertAmount(helper, chest.countItem(Items.COBBLESTONE), 12, "stored where the priority is highest");
			try (Transaction transaction = Transaction.openOuter()) {
				assertAmount(helper, stock(helper).extract(ItemVariant.of(Items.DIRT), 30, transaction), 30, "taken out of the chest");
				transaction.commit();
			}

			assertAmount(helper, chest.countItem(Items.DIRT), 20, "left in the chest");
			chest.setItem(5, new ItemStack(Items.GOLD_INGOT, 3));
		});
		helper.runAtTickTime(150, () -> {
			assertAmount(helper, stored(helper, Items.GOLD_INGOT), 3, "put in by hand");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void interfaceKeepsAStock(GameTestHelper helper) {
		build(helper);
		LogisticsMenu menu = arm(helper, ModBlocks.INTERFACE_PANEL);
		list(menu, 0, Items.DIRT);
		for (int slot = 0; slot < menu.slots.size(); slot++) {
			if (menu.listIndex(slot) == 0) {
				menu.setNumber(slot, 40);
			}
		}

		// A hopper below it takes out what it holds.
		helper.setBlock(DEVICE.below(), Blocks.HOPPER);
		helper.runAtTickTime(5, () -> store(helper, Items.DIRT, 100));
		helper.runAtTickTime(180, () -> {
			int hopper = ((Container)helper.getLevel().getBlockEntity(helper.absolutePos(DEVICE.below()))).countItem(Items.DIRT);
			helper.assertTrue(hopper > 5, "the hopper got " + hopper);
			long held = 100 - hopper - stored(helper, Items.DIRT);
			helper.assertTrue(held >= 30 && held <= 40, "the interface holds " + held);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void breakerAndPlacer(GameTestHelper helper) {
		build(helper);
		LogisticsMenu breaker = arm(helper, ModBlocks.BREAKER_PANEL);
		list(breaker, 0, Items.DIRT);
		helper.setBlock(TARGET, Blocks.DIRT);
		BlockPos second = new BlockPos(2, 2, 5);
		helper.setBlock(new BlockPos(2, 2, 1), ModBlocks.BREAKER_PANEL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
		list(menu(helper, new BlockPos(2, 2, 1)), 0, Items.DIRT);
		helper.setBlock(new BlockPos(1, 2, 1), Blocks.GLASS);
		list(arm(helper, ModBlocks.PLACER_PANEL, second), 0, Items.DIRT);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, TARGET);
			helper.assertBlockPresent(Blocks.DIRT, second.west());
			helper.assertBlockPresent(Blocks.GLASS, new BlockPos(1, 2, 1));
		});
	}

	@GameTest(maxTicks = 200)
	public void levelSensorGivesASignal(GameTestHelper helper) {
		build(helper);
		LogisticsMenu menu = arm(helper, ModBlocks.LEVEL_SENSOR);
		list(menu, 0, Items.DIRT);
		menu.setNumber(LogisticsMenu.LIMIT, 20);
		helper.runAtTickTime(40, () -> {
			helper.assertBlockProperty(DEVICE, LevelSensorBlock.POWERED, false);
			store(helper, Items.DIRT, 20);
		});
		helper.runAtTickTime(100, () -> {
			helper.assertBlockProperty(DEVICE, LevelSensorBlock.POWERED, true);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void switchCableOpens(GameTestHelper helper) {
		build(helper);
		cable(helper, CABLE, ModBlocks.SWITCH_CABLE);
		BlockPos end = new BlockPos(2, 2, 5);
		arm(helper, ModBlocks.IMPORTER, end);
		helper.runAtTickTime(20, () -> {
			helper.assertTrue(helper.getBlockEntity(end, LogisticsBlockEntity.class).network() == network(helper), "not joined without a signal");
			helper.setBlock(CABLE.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(50, () -> {
			helper.assertTrue(helper.getBlockEntity(end, LogisticsBlockEntity.class).network() != network(helper), "still joined with a signal");
			helper.succeed();
		});
	}

	// ---- autocrafting

	private static Entry entry(ItemLike item, long amount) {
		return new Entry(ItemVariant.of(item), amount);
	}

	private static ItemStack blueprint(GameTestHelper helper, Blueprint.Kind kind, List<Entry> grid, Entry... results) {
		Entry[] in = new Entry[Blueprint.INPUTS];
		for (int i = 0; i < grid.size(); i++) {
			in[i] = grid.get(i).amount() == 0 ? null : grid.get(i);
		}

		Entry[] out = new Entry[Blueprint.OUTPUTS];
		System.arraycopy(results, 0, out, 0, results.length);
		Blueprint blueprint = Blueprint.write(helper.getLevel(), kind, in, out, 0);
		helper.assertTrue(blueprint != null, "no recipe for " + grid);
		ItemStack stack = new ItemStack(ModItems.BLUEPRINT);
		stack.set(ModComponents.BLUEPRINT, blueprint);
		return stack;
	}

	private static final Entry NOTHING = entry(Items.DIRT, 0);

	private static final BlockPos DISPATCHER = new BlockPos(2, 2, 4);

	/** A dispatcher with a fabricator on it, and a mainframe of two blocks. */
	private static void buildCrafting(GameTestHelper helper, ItemStack... blueprints) {
		build(helper);
		helper.setBlock(DISPATCHER, ModBlocks.DISPATCHER);
		for (int i = 0; i < blueprints.length; i++) {
			helper.getBlockEntity(DISPATCHER, DispatcherBlockEntity.class).inventory().setItem(i, blueprints[i]);
		}

		helper.setBlock(DISPATCHER.west(), ModBlocks.FABRICATOR);
		helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.MAINFRAME_MEMORIES.get(1));
		helper.setBlock(new BlockPos(5, 2, 4), ModBlocks.MAINFRAME_UNIT);
	}

	@GameTest(maxTicks = 400)
	public void networkCraftsInSteps(GameTestHelper helper) {
		buildCrafting(
			helper, blueprint(helper, Blueprint.Kind.CRAFTING, List.of(entry(Items.OAK_LOG, 1))),
			blueprint(helper, Blueprint.Kind.CRAFTING, List.of(entry(Items.OAK_PLANKS, 1), entry(Items.OAK_PLANKS, 1), NOTHING, entry(Items.OAK_PLANKS, 1), entry(Items.OAK_PLANKS, 1)))
		);
		helper.runAtTickTime(40, () -> {
			helper.assertBlockProperty(new BlockPos(4, 2, 4), MainframeBlock.FORMED, true);
			helper.assertBlockProperty(new BlockPos(5, 2, 4), MainframeBlock.FORMED, true);
			helper.assertTrue(network(helper).crafting().craftable().contains(ItemVariant.of(Items.CRAFTING_TABLE)), "no crafting table to order");
			store(helper, Items.OAK_LOG, 4);
			CraftingPlan tooMany = network(helper).crafting().plan(ItemVariant.of(Items.CRAFTING_TABLE), 5);
			helper.assertTrue(!tooMany.isComplete(), "a plan for 5 from 4 logs");
			assertAmount(helper, tooMany.tree().stream().mapToLong(CraftingPlan.Node::missing).max().orElse(0), 1, "logs missing");
			CraftingPlan plan = network(helper).crafting().plan(ItemVariant.of(Items.CRAFTING_TABLE), 4);
			helper.assertTrue(plan.isComplete(), "the plan is not complete");
			assertAmount(helper, plan.crafts(), 8, "crafts");
			helper.assertTrue(network(helper).crafting().start(plan, null), "no mainframe took it");
			assertAmount(helper, stored(helper, Items.OAK_LOG), 0, "logs left");
		});
		helper.runAtTickTime(60, () -> helper.assertTrue(network(helper).crafting().mainframes().getFirst().info().goal().isPresent(), "no job"));
		helper.runAtTickTime(360, () -> {
			assertAmount(helper, stored(helper, Items.CRAFTING_TABLE), 4, "crafting tables");
			assertAmount(helper, stored(helper, Items.OAK_PLANKS), 0, "planks left over");
			helper.assertTrue(network(helper).crafting().mainframes().getFirst().isFree(), "the job has not ended");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void cancellingGivesEverythingBack(GameTestHelper helper) {
		buildCrafting(helper, blueprint(helper, Blueprint.Kind.CRAFTING, List.of(entry(Items.OAK_LOG, 1))));
		helper.runAtTickTime(40, () -> {
			store(helper, Items.OAK_LOG, 50);
			helper.assertTrue(network(helper).crafting().start(network(helper).crafting().plan(ItemVariant.of(Items.OAK_PLANKS), 200), null), "no mainframe took it");
		});
		helper.runAtTickTime(120, () -> network(helper).crafting().mainframes().getFirst().cancel());
		helper.runAtTickTime(220, () -> {
			long planks = stored(helper, Items.OAK_PLANKS);
			helper.assertTrue(planks > 0, "nothing was made");
			assertAmount(helper, stored(helper, Items.OAK_LOG) * 4 + planks, 200, "logs and planks");
			helper.succeed();
		});
	}

	/** The machine pushes what it made back into the dispatcher. */
	@GameTest(maxTicks = 600)
	public void networkUsesAMachine(GameTestHelper helper) {
		buildCrafting(helper, blueprint(helper, Blueprint.Kind.MACHINE, List.of(entry(Items.COAL, 1)), entry(ModItems.COAL_DUST, 1)));
		helper.setBlock(DISPATCHER.west(), ModBlocks.CRUSHER);
		DeviceBlockEntity crusher = helper.getBlockEntity(DISPATCHER.west(), DeviceBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		crusher.createMenu(1, player.getInventory(), player).clickMenuButton(player, com.extractmaps.bigfatmod.machine.DeviceMenu.BUTTON_EJECT);
		helper.setBlock(DISPATCHER.west().above(), ModBlocks.CREATIVE_BATTERY);
		helper.runAtTickTime(40, () -> {
			store(helper, Items.COAL, 3);
			helper.assertTrue(network(helper).crafting().start(network(helper).crafting().plan(ItemVariant.of(ModItems.COAL_DUST), 3), null), "no mainframe took it");
		});
		helper.runAtTickTime(560, () -> {
			assertAmount(helper, stored(helper, ModItems.COAL_DUST), 3, "coal dust");
			helper.assertTrue(network(helper).crafting().mainframes().getFirst().isFree(), "the job has not ended");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void sensorWithACraftingCardKeepsStock(GameTestHelper helper) {
		buildCrafting(helper, blueprint(helper, Blueprint.Kind.CRAFTING, List.of(entry(Items.OAK_LOG, 1))));
		BlockPos sensor = new BlockPos(2, 2, 2);
		LogisticsMenu menu = arm(helper, ModBlocks.LEVEL_SENSOR, sensor);
		list(menu, 0, Items.OAK_PLANKS);
		menu.setNumber(LogisticsMenu.LIMIT, 12);
		card(menu, Card.CRAFTING);
		helper.runAtTickTime(20, () -> store(helper, Items.OAK_LOG, 30));
		helper.runAtTickTime(380, () -> {
			assertAmount(helper, stored(helper, Items.OAK_PLANKS), 12, "planks kept in stock");
			assertAmount(helper, stored(helper, Items.OAK_LOG), 27, "logs left");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void blueprintTerminalWrites(GameTestHelper helper) {
		build(helper);
		BlockPos terminal = CABLE.above();
		helper.setBlock(terminal, ModBlocks.BLUEPRINT_TERMINAL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
		helper.runAtTickTime(20, () -> {
			Player player = helper.makeMockServerPlayerInLevel();
			player.snapTo(helper.absoluteVec(Vec3.atCenterOf(terminal)));
			TerminalMenu menu = (TerminalMenu)((MenuProvider)helper.getLevel().getBlockEntity(helper.absolutePos(terminal))).createMenu(1, player.getInventory(), player);
			menu.handle(new TerminalMenu.FillDesk(1, Blueprint.Kind.CRAFTING, List.of(new Blueprint.Input(0, entry(Items.OAK_LOG, 1))), List.of()));
			int paper = -1;
			for (int slot = 0; slot < menu.slots.size(); slot++) {
				if (menu.getSlot(slot).x == TerminalMenu.DESK_PAPER_X && paper < 0) {
					paper = slot;
				}
			}

			menu.getSlot(paper).set(new ItemStack(ModItems.BLUEPRINT, 5));
			menu.clickMenuButton(player, TerminalMenu.BUTTON_WRITE);
			Blueprint written = menu.getSlot(paper + 1).getItem().get(ModComponents.BLUEPRINT);
			helper.assertTrue(written != null && written.main().equals(entry(Items.OAK_PLANKS, 4)), "wrote " + written);
			assertAmount(helper, menu.getSlot(paper).getItem().getCount(), 4, "blank ones left");
			player.discard();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void speedCardsMakeMachinesFaster(GameTestHelper helper) {
		BlockPos plain = new BlockPos(1, 2, 1);
		BlockPos fast = new BlockPos(5, 2, 1);
		for (BlockPos pos : List.of(plain, fast)) {
			helper.setBlock(pos, ModBlocks.CRUSHER);
			helper.setBlock(pos.above(), ModBlocks.CREATIVE_BATTERY);
			helper.getBlockEntity(pos, DeviceBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 64));
		}

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		var menu = helper.getBlockEntity(fast, DeviceBlockEntity.class).createMenu(1, player.getInventory(), player);
		for (int i = 1; i <= 3; i++) {
			menu.getSlot(menu.slots.size() - i).set(new ItemStack(Card.SPEED.item()));
		}

		helper.runAtTickTime(190, () -> {
			int slow = 64 - helper.getBlockEntity(plain, DeviceBlockEntity.class).getItem(0).getCount();
			int quick = 64 - helper.getBlockEntity(fast, DeviceBlockEntity.class).getItem(0).getCount();
			helper.assertTrue(slow > 0 && quick >= slow * 2, "crushed " + slow + " without cards and " + quick + " with them");
			helper.succeed();
		});
	}
}
