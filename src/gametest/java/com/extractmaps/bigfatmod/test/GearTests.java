package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.building.Engineer;
import com.extractmaps.bigfatmod.building.LightFixtureBlock;
import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.far.FarMenu;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.tool.BlockTool;
import com.extractmaps.bigfatmod.tool.DroneDockBlockEntity;
import com.extractmaps.bigfatmod.tool.ScannerItem;
import com.extractmaps.bigfatmod.tool.SprayerItem;
import com.extractmaps.bigfatmod.tool.StaffItem;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tools, building blocks, the engineer and drones. */
public class GearTests {
	private static ServerPlayer player(GameTestHelper helper, BlockPos pos) {
		// The one that the game has for tests is always in creative mode.
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "survival-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(pos));
		player.teleportTo(place.x, place.y, place.z);
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack tool, BlockPos pos) {
		BlockPos there = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(there).add(0, 0.5, 0), Direction.UP, there, false);
		BlockTool item = (BlockTool)tool.getItem();
		helper.assertTrue(item.worksOn(helper.getLevel(), player, tool, hit), tool + " does not work on " + helper.getBlockState(pos));
		item.useOnBlock(player, tool, hit);
	}

	private static ItemStack charged(Item item) {
		ItemStack stack = new ItemStack(item);
		stack.set(ModComponents.POWER, 50_000L);
		return stack;
	}

	private static void cable(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Block.updateFromNeighbourShapes(ModBlocks.NETWORK_CABLE.defaultBlockState(), helper.getLevel(), helper.absolutePos(pos)));
	}

	private static void inlet(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ModBlocks.POWER_INLET);
		helper.getBlockEntity(pos, PowerInletBlockEntity.class).insert(PowerInletBlockEntity.CAPACITY);
	}

	@GameTest
	public void wrenchTurnsAndPicksUp(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		ServerPlayer player = player(helper, pos.west());
		ItemStack wrench = new ItemStack(ModItems.WRENCH);
		helper.setBlock(pos, ModBlocks.CRUSHER);
		Direction before = helper.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING);
		use(helper, player, wrench, pos);
		helper.assertTrue(helper.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING) != before, "it did not turn");
		player.setShiftKeyDown(true);
		use(helper, player, wrench, pos);
		helper.assertBlockPresent(Blocks.AIR, pos);
		helper.assertTrue(player.getInventory().countItem(BuiltInRegistries.ITEM.getValue(com.extractmaps.bigfatmod.BigFatMod.id("crusher"))) == 1, "the crusher is gone");
		player.discard();
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void scannerFindsWhatIsBroken(GameTestHelper helper) {
		for (int x = 1; x <= 3; x++) {
			cable(helper, new BlockPos(x, 2, 2));
		}
		helper.setBlock(new BlockPos(3, 2, 3), ModBlocks.DRIVE_BAY);
		ServerPlayer player = player(helper, new BlockPos(1, 2, 3));
		helper.runAtTickTime(20, () -> {
			DriveBayBlockEntity bay = helper.getBlockEntity(new BlockPos(3, 2, 3), DriveBayBlockEntity.class);
			helper.assertTrue(ScannerItem.broken(bay.network()).contains(bay.getBlockPos()), "it does not see the drive bay without power");
			use(helper, player, new ItemStack(ModItems.NETWORK_SCANNER), new BlockPos(1, 2, 2));
			helper.assertTrue(player.containerMenu instanceof com.extractmaps.bigfatmod.network.NetworkMenu menu && menu.stillValid(player), "no list");
			player.discard();
			helper.succeed();
		});
	}

	@GameTest
	public void sprayerPaints(GameTestHelper helper) {
		helper.assertTrue(SprayerItem.painted(Blocks.GLASS, DyeColor.LIGHT_BLUE) == block("light_blue_stained_glass"), "glass");
		helper.assertTrue(SprayerItem.painted(block("light_blue_stained_glass_pane"), null) == Blocks.GLASS_PANE, "glass pane");
		helper.assertTrue(SprayerItem.painted(block("light_blue_wool"), DyeColor.RED) == block("red_wool"), "wool");
		helper.assertTrue(SprayerItem.painted(block("red_wool"), null) == null && SprayerItem.painted(Blocks.STONE, DyeColor.RED) == null, "painted too much");
		BlockPos pos = new BlockPos(3, 2, 3);
		cable(helper, pos);
		ServerPlayer player = player(helper, pos.west());
		ItemStack sprayer = new ItemStack(ModItems.COLOR_SPRAYER);
		sprayer.set(ModComponents.PAINT, new SprayerItem.Paint(Optional.of(DyeColor.RED), 0));
		use(helper, player, sprayer, pos);
		helper.assertBlockPresent(ModBlocks.NETWORK_CABLE, pos);
		player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_dye")), 2));
		use(helper, player, sprayer, pos);
		helper.assertBlockPresent(ModBlocks.COLORED_CABLES.get(DyeColor.RED), pos);
		helper.assertTrue(sprayer.get(ModComponents.PAINT).left() == SprayerItem.BLOCKS_PER_DYE - 1, "no paint was used");
		player.discard();
		helper.succeed();
	}

	private static Block block(String name) {
		return BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(name));
	}

	@GameTest
	public void heatToolMeltsAndFreezes(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		ServerPlayer player = player(helper, pos.above());
		player.setXRot(90);
		ItemStack tool = charged(ModItems.HEAT_TOOL);
		for (Block[] change : new Block[][] {{Blocks.ICE, Blocks.WATER}, {Blocks.SAND, Blocks.GLASS}, {Blocks.COBBLESTONE, Blocks.STONE}}) {
			helper.setBlock(pos, change[0]);
			use(helper, player, tool, pos);
			helper.assertBlockPresent(change[1], pos);
		}
		tool.set(ModComponents.COLD, true);
		helper.setBlock(pos, Blocks.LAVA);
		use(helper, player, tool, pos);
		helper.assertBlockPresent(Blocks.OBSIDIAN, pos);
		helper.assertTrue(tool.get(ModComponents.POWER) == 48_000, "it has " + tool.get(ModComponents.POWER));
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void weaponsHitAndUsePower(GameTestHelper helper) {
		ServerPlayer player = player(helper, new BlockPos(1, 2, 3));
		player.setYRot(-90);
		player.setXRot(20);
		player.setYHeadRot(-90);
		for (int x = 1; x < 7; x++) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
		}
		var near = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
		var far = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
		player.setXRot(5);
		ItemStack cannon = charged(ModItems.RAIL_CANNON);
		player.setItemInHand(InteractionHand.MAIN_HAND, cannon);
		cannon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(near.getHealth() == near.getMaxHealth(), "it shot without ammunition");
		player.getInventory().add(new ItemStack(ModItems.DENSE_MATTER, 2));
		cannon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() < far.getMaxHealth(), "it did not go through both");
		helper.assertTrue(player.getInventory().countItem(ModItems.DENSE_MATTER) == 1 && cannon.get(ModComponents.POWER) == 48_000, "wrong use");

		ItemStack staff = charged(ModItems.CHARGED_STAFF);
		player.setItemInHand(InteractionHand.MAIN_HAND, staff);
		float bonus = staff.getItem().getAttackDamageBonus(near, 4, helper.getLevel().damageSources().playerAttack(player));
		helper.assertTrue(bonus == StaffItem.EXTRA_DAMAGE, "no extra damage");
		staff.getItem().hurtEnemy(staff, near, player);
		helper.assertTrue(staff.get(ModComponents.POWER) == 49_000, "the staff used no power");
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void engraverNamesMachines(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		ServerPlayer player = player(helper, pos.west());
		ItemStack engraver = new ItemStack(ModItems.ENGRAVER);
		player.setItemInHand(InteractionHand.MAIN_HAND, engraver);
		engraver.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		FarMenu menu = (FarMenu)player.containerMenu;
		helper.assertTrue(menu.kind() == FarKind.ENGRAVER, "wrong menu");
		menu.getSlot(0).set(new ItemStack(ModItems.STEEL_PLATE, 2));
		menu.handle(new FarMenu.Written(menu.containerId, "Ore line"));
		ItemStack plate = menu.getSlot(1).getItem().copy();
		helper.assertTrue(plate.is(ModItems.NAME_PLATE) && menu.getSlot(0).getItem().getCount() == 1, "no name plate");
		player.closeContainer();
		helper.assertTrue(player.getInventory().countItem(ModItems.STEEL_PLATE) == 1 && player.getInventory().countItem(ModItems.NAME_PLATE) == 1, "the rest was lost");
		helper.setBlock(pos, ModBlocks.CRUSHER);
		use(helper, player, plate, pos);
		Component name = ((MenuProvider)helper.getLevel().getBlockEntity(helper.absolutePos(pos))).getDisplayName();
		helper.assertTrue(name.getString().equals("Ore line"), "it is called " + name.getString());
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void nexiteToolsBringLuck(GameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(BuiltInRegistries.ITEM.getValue(com.extractmaps.bigfatmod.BigFatMod.id("nexite_pickaxe")));
		helper.assertTrue(pickaxe.getOrDefault(DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).size() == 1, "no luck");
		helper.assertTrue(pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()) && pickaxe.getMaxDamage() == 1800, "too weak");
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void tinyExplosiveBreaksLittle(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 3, 3);
		helper.setBlock(pos, ModBlocks.TINY_EXPLOSIVE);
		helper.setBlock(pos.east(), Blocks.DIRT);
		helper.setBlock(pos.west(3), Blocks.DIRT);
		helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
		helper.runAtTickTime(60, () -> {
			helper.assertBlockPresent(Blocks.AIR, pos);
			helper.assertBlockPresent(Blocks.AIR, pos.east());
			helper.assertBlockPresent(Blocks.DIRT, pos.west(3));
			helper.succeed();
		});
	}

	@GameTest
	public void redstoneTurnsLightsOff(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, ModBlocks.LIGHT_FIXTURE);
		helper.assertTrue(helper.getBlockState(pos).getLightEmission() == 15, "it is dark");
		helper.setBlock(pos.west(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockProperty(pos, LightFixtureBlock.LIT, false);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void droneRepairsAndBrings(GameTestHelper helper) {
		BlockPos dockPos = new BlockPos(1, 2, 2);
		inlet(helper, new BlockPos(1, 2, 1));
		for (int x = 2; x <= 6; x++) {
			cable(helper, new BlockPos(x, 2, 2));
		}
		BlockPos bayPos = new BlockPos(2, 2, 3);
		helper.setBlock(bayPos, ModBlocks.DRIVE_BAY);
		helper.getBlockEntity(bayPos, DriveBayBlockEntity.class).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(1)));
		helper.setBlock(dockPos, ModBlocks.DRONE_DOCK);
		DroneDockBlockEntity dock = helper.getBlockEntity(dockPos, DroneDockBlockEntity.class);
		ServerPlayer player = player(helper, new BlockPos(5, 2, 5));
		dock.setOwner(player);
		BlockPos broken = new BlockPos(5, 2, 2);
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(dock.isOnline(), "the dock is " + dock.networkState());
			Stock stock = dock.stock();
			try (Transaction transaction = Transaction.openOuter()) {
				stock.insert(ItemVariant.of(ModItems.NETWORK_CABLE), 3, transaction);
				stock.insert(ItemVariant.of(Items.TORCH), 40, transaction);
				transaction.commit();
			}
			// As an explosion does it.
			helper.setBlock(broken, Blocks.AIR);
		});
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(helper.getBlockState(broken).getBlock() instanceof CableBlock, "the cable is still broken");
			helper.assertTrue(helper.getBlockState(broken).getValue(CableBlock.SIDES.get(Direction.WEST)), "the cable is not joined");
			helper.assertTrue(dock.stock().amount(ItemVariant.of(ModItems.NETWORK_CABLE)) == 2, "it used no cable");
			dock.container().setItem(0, new ItemStack(Items.TORCH, 16));
		});
		helper.runAtTickTime(180, () -> {
			helper.assertTrue(player.getInventory().countItem(Items.TORCH) == 16, "the player has " + player.getInventory().countItem(Items.TORCH) + " torches");
			helper.assertTrue(dock.stock().amount(ItemVariant.of(Items.TORCH)) == 24, "wrong number left");
			player.discard();
			helper.succeed();
		});
	}

	/** It can be a while before it looks for work again. */
	@GameTest(maxTicks = 800)
	public void villagerBecomesEngineer(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 1, 5)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(new BlockPos(3, 2, 3), ModBlocks.CELL_WORKBENCH);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(2, 2, 2));
		helper.succeedWhen(() -> {
			helper.assertTrue(villager.getVillagerData().profession().is(Engineer.KEY), "it has no job");
			helper.assertTrue(villager.getOffers().size() == 2, "it has " + villager.getOffers().size() + " trades");
		});
	}
}
