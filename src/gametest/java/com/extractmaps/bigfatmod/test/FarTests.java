package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.card.SettingsCardItem;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.far.ChunkAnchorBlockEntity;
import com.extractmaps.bigfatmod.far.ConnectorBlockEntity;
import com.extractmaps.bigfatmod.far.GateBlockEntity;
import com.extractmaps.bigfatmod.far.SpaceFolderBlockEntity;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.far.WormholeBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Everything at the far end. Pocket realms are tested in the client test, because these tests run without our dimensions. */
public class FarTests {
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);

	private static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos, Class<T> type) {
		return helper.getBlockEntity(pos, type);
	}

	private static void inlet(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ModBlocks.POWER_INLET);
		at(helper, pos, PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
	}

	private static void cable(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Block.updateFromNeighbourShapes(ModBlocks.NETWORK_CABLE.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos)));
	}

	private static void assertOnline(GameTestHelper helper, NetworkDevice device) {
		helper.assertTrue(device.networkState() == NetworkState.ONLINE, device.getBlockState().getBlock() + " is " + device.networkState());
	}

	private static void link(WormholeBlockEntity a, WormholeBlockEntity b, ServerPlayer player) {
		ItemStack card = new ItemStack(ModItems.SETTINGS_CARD);
		player.setShiftKeyDown(true);
		SettingsCardItem.use(card, a, player);
		player.setShiftKeyDown(false);
		SettingsCardItem.use(card, b, player);
	}

	/** A cable with a wormhole at each end, which both look at a chest. */
	@GameTest(maxTicks = 100)
	public void wormholeCarriesItemsAndChannels(GameTestHelper helper) {
		inlet(helper, new BlockPos(3, 2, 2));
		for (int x = 2; x <= 5; x++) {
			cable(helper, new BlockPos(x, 2, 3));
		}
		BlockPos left = new BlockPos(1, 2, 3);
		BlockPos right = new BlockPos(6, 2, 3);
		helper.setBlock(left, ModBlocks.WORMHOLE_LINK.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
		helper.setBlock(right, ModBlocks.WORMHOLE_LINK.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
		helper.setBlock(right.east(), Blocks.CHEST);
		WormholeBlockEntity a = at(helper, left, WormholeBlockEntity.class);
		WormholeBlockEntity b = at(helper, right, WormholeBlockEntity.class);
		helper.runAtTickTime(25, () -> {
			assertOnline(helper, a);
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			link(a, b, player);
			var storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(left), Direction.WEST);
			helper.assertTrue(storage != null, "no way through");
			try (Transaction transaction = Transaction.openOuter()) {
				helper.assertTrue(storage.insert(COBBLE, 10, transaction) == 10, "it took no items");
				transaction.commit();
			}
			helper.assertTrue(at(helper, right.east(), BaseContainerBlockEntity.class).countItem(Items.COBBLESTONE) == 10, "nothing came out");
			helper.setBlock(right.east(), ModBlocks.DRIVE_BAY);
			inlet(helper, left.west().north());
			cable(helper, left.west());
			a.press(player, WormholeBlockEntity.Carries.CHANNELS.ordinal());
			player.discard();
		});
		helper.runAtTickTime(60, () -> {
			assertOnline(helper, at(helper, right.east(), DriveBayBlockEntity.class));
			helper.succeed();
		});
	}

	private static BlockPos gate(GameTestHelper helper, int z) {
		for (int x = 0; x < 5; x++) {
			for (int y = 0; y < 5; y++) {
				if (x == 0 || x == 4 || y == 0 || y == 4) {
					helper.setBlock(new BlockPos(1 + x, 1 + y, z), ModBlocks.QUANTUM_GATE);
				}
			}
		}
		inlet(helper, new BlockPos(0, 1, z));
		return new BlockPos(1, 1, z);
	}

	@GameTest(maxTicks = 200)
	public void gatesShareTheirNetworksAndLetThrough(GameTestHelper helper) {
		GateBlockEntity a = at(helper, gate(helper, 1), GateBlockEntity.class);
		GateBlockEntity b = at(helper, gate(helper, 6), GateBlockEntity.class);
		BlockPos drive = new BlockPos(6, 1, 6);
		helper.setBlock(drive, ModBlocks.DRIVE_BAY);
		at(helper, drive, DriveBayBlockEntity.class).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(1)));
		ItemStack singularity = new ItemStack(ModItems.LINKED_SINGULARITY);
		singularity.set(ModComponents.LINK, 987654L + helper.absolutePos(BlockPos.ZERO).asLong());
		a.heart().container().setItem(0, singularity.copy());
		b.heart().container().setItem(0, singularity.copy());
		helper.runAtTickTime(120, () -> {
			GateBlockEntity heart = a.heart();
			assertOnline(helper, heart);
			helper.assertTrue(heart.numbers().get(2).getAsLong() == 1, "the gate is not open: ring " + heart.numbers().get(1).getAsLong() + ", other " + heart.numbers().get(5).getAsLong());
			helper.assertBlockPresent(ModBlocks.GATE_SURFACE, new BlockPos(3, 3, 1));
			Stock stock = heart.network().stock();
			try (Transaction transaction = Transaction.openOuter()) {
				helper.assertTrue(stock.insert(COBBLE, 64, transaction) == 64, "the other side took nothing");
				transaction.commit();
			}
			helper.assertTrue(at(helper, drive, DriveBayBlockEntity.class).stock().amount(COBBLE) == 64, "it isn't on the other side");
			var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(3, 2, 1));
			heart.sendThrough(pig);
			helper.runAfterDelay(2, () -> {
				helper.assertEntityPresent(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(3, 2, 6), 2.0);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void spaceFolderSwapsARoom(GameTestHelper helper) {
		for (int i = 0; i < 8; i++) {
			helper.setBlock(new BlockPos(2 + (i & 1) * 4, 1 + (i >> 1 & 1) * 4, 2 + (i >> 2) * 4), ModBlocks.SPACE_PYLON);
		}
		BlockPos port = new BlockPos(1, 1, 2);
		helper.setBlock(port, ModBlocks.SPACE_PORT);
		inlet(helper, port.north());
		BlockPos inside = new BlockPos(4, 3, 4);
		helper.setBlock(inside, Blocks.CHEST);
		at(helper, inside, BaseContainerBlockEntity.class).setItem(3, new ItemStack(Items.DIAMOND, 5));
		SpaceFolderBlockEntity folder = at(helper, port, SpaceFolderBlockEntity.class);
		folder.container().setItem(0, new ItemStack(ModItems.SPACE_CELLS.get(4)));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runAtTickTime(45, () -> {
			helper.assertTrue(folder.problem() == SpaceFolderBlockEntity.Problem.NONE, "problem: " + folder.problem());
			folder.press(player, SpaceFolderBlockEntity.BUTTON_SWAP);
			helper.assertBlockPresent(Blocks.AIR, inside);
			helper.assertItemEntityNotPresent(Items.DIAMOND, inside, 5.0);
			ItemStack full = folder.container().removeItem(1, 1);
			helper.assertTrue(full.has(ModComponents.SPACE), "the cell is empty");
			folder.container().setItem(0, full);
			at(helper, port.north(), PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
		});
		helper.runAtTickTime(90, () -> {
			folder.press(player, SpaceFolderBlockEntity.BUTTON_SWAP);
			player.discard();
			helper.assertBlockPresent(Blocks.CHEST, inside);
			helper.assertTrue(at(helper, inside, BaseContainerBlockEntity.class).countItem(Items.DIAMOND) == 5, "the chest came back empty");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100, padding = 12)
	public void starforgeBurnsAndMakesPower(GameTestHelper helper) {
		BlockPos pos = new BlockPos(4, 3, 0);
		helper.setBlock(pos, ModBlocks.STARFORGE);
		StarforgeBlockEntity forge = at(helper, pos, StarforgeBlockEntity.class);
		forge.ring().forEach(ring -> helper.getLevel().setBlockAndUpdate(ring, ModBlocks.STAR_RING.defaultBlockState()));
		// The walls around a test are in the way.
		BlockPos.betweenClosed(forge.center().offset(-2, -2, -2), forge.center().offset(2, 2, 2)).forEach(free -> helper.getLevel().setBlockAndUpdate(free, Blocks.AIR.defaultBlockState()));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		forge.insert(forge.capacity());
		forge.container().setItem(0, new ItemStack(ModItems.SINGULARITY));
		forge.container().setItem(1, new ItemStack(ModItems.DENSE_MATTER, 64));
		BlockPos battery = pos.above();
		helper.setBlock(battery, ModBlocks.LARGE_BATTERY);
		helper.runAtTickTime(25, () -> {
			forge.press(player, StarforgeBlockEntity.BUTTON_LIGHT);
			helper.assertTrue(forge.numbers().getFirst().getAsLong() == 1, "no star: ring " + forge.numbers().get(4).getAsLong() + " of " + StarforgeBlockEntity.ringSize());
		});
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(at(helper, battery, com.extractmaps.bigfatmod.machine.BatteryBlockEntity.class).stored() > 100_000, "the battery has " + at(helper, battery, com.extractmaps.bigfatmod.machine.BatteryBlockEntity.class).stored());
			helper.getLevel().setBlockAndUpdate(forge.ring().getFirst(), Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(90, () -> {
			helper.assertTrue(forge.numbers().getFirst().getAsLong() == 0, "it burns without its ring");
			player.discard();
			forge.ring().forEach(ring -> helper.getLevel().setBlockAndUpdate(ring, Blocks.AIR.defaultBlockState()));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void connectorsCarryPower(GameTestHelper helper) {
		ItemStack stack = new ItemStack(ModItems.QUANTUM_CONNECTOR, 2);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		stack.getItem().inventoryTick(stack, helper.getLevel(), player, null);
		BlockPos in = new BlockPos(1, 2, 1);
		BlockPos out = new BlockPos(6, 2, 6);
		for (BlockPos pos : new BlockPos[] {in, out}) {
			helper.setBlock(pos, ModBlocks.QUANTUM_CONNECTOR);
			at(helper, pos, ConnectorBlockEntity.class).applyComponentsFromItemStack(stack);
		}
		helper.setBlock(in.above(), ModBlocks.CREATIVE_BATTERY);
		helper.setBlock(out.above(), ModBlocks.SMALL_BATTERY);
		ConnectorBlockEntity a = at(helper, in, ConnectorBlockEntity.class);
		ConnectorBlockEntity b = at(helper, out, ConnectorBlockEntity.class);
		helper.runAtTickTime(5, () -> {
			if (a.numbers().getFirst().getAsLong() == 0) {
				a.press(player, ConnectorBlockEntity.BUTTON_SWAP);
			}
			helper.assertTrue(b.numbers().getFirst().getAsLong() == 0, "both ends take power in");
		});
		helper.runAtTickTime(60, () -> {
			long stored = at(helper, out.above(), com.extractmaps.bigfatmod.machine.BatteryBlockEntity.class).stored();
			helper.assertTrue(stored >= 2000, "only " + stored + " NV came out");
			player.discard();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void wirelessTerminalWorksNearItsBeacon(GameTestHelper helper) {
		BlockPos beacon = new BlockPos(3, 2, 3);
		inlet(helper, beacon.west());
		helper.setBlock(beacon, ModBlocks.WIRELESS_BEACON);
		helper.setBlock(beacon.east(), ModBlocks.DRIVE_BAY);
		at(helper, beacon.east(), DriveBayBlockEntity.class).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(1)));
		helper.runAtTickTime(25, () -> {
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.snapTo(helper.absoluteVec(new Vec3(5, 2, 5)));
			ItemStack terminal = new ItemStack(ModItems.WIRELESS_CRAFTING_TERMINAL);
			at(helper, beacon, BeaconBlockEntity.class).link(terminal, player);
			player.setItemInHand(InteractionHand.MAIN_HAND, terminal);
			terminal.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(!(player.containerMenu instanceof TerminalMenu), "it works without power");
			terminal.set(ModComponents.POWER, 50_000L);
			terminal.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.containerMenu instanceof TerminalMenu menu && menu.stillValid(player), "it did not open");
			TerminalMenu menu = (TerminalMenu)player.containerMenu;
			menu.setCarried(new ItemStack(Items.COBBLESTONE, 20));
			menu.handle(new TerminalMenu.Click(menu.containerId, TerminalMenu.Action.LEFT, java.util.Optional.empty()));
			helper.assertTrue(at(helper, beacon.east(), DriveBayBlockEntity.class).stock().amount(COBBLE) == 20, "nothing was stored");
			player.snapTo(helper.absoluteVec(new Vec3(40, 2, 5)));
			helper.assertTrue(!menu.stillValid(player), "it works from too far away");
			player.closeContainer();
			player.discard();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void chunkAnchorKeepsItsNetworkLoaded(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		inlet(helper, pos.west());
		helper.setBlock(pos, ModBlocks.CHUNK_ANCHOR);
		ChunkAnchorBlockEntity anchor = at(helper, pos, ChunkAnchorBlockEntity.class);
		helper.runAtTickTime(50, () -> {
			helper.assertTrue(Long.bitCount(anchor.numbers().get(1).getAsLong()) >= 1, "it keeps no chunks");
			helper.assertTrue(anchor.isLoading(net.minecraft.world.level.ChunkPos.containing(helper.absolutePos(pos))), "not even its own");
			helper.succeed();
		});
	}
}
