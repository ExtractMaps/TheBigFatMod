package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.grave.Graves;
import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.MachineInfo;
import com.extractmaps.bigfatmod.qol.map.MapMarks;
import com.extractmaps.bigfatmod.qol.map.MapSync;
import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class MapTests {
	@GameTest
	public void villagersKeepTheirNames(GameTestHelper helper) {
		var villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(2, 1, 2));
		String name = VillagerNames.of(villager);
		helper.assertTrue(name != null && !name.isBlank(), "the villager has no name");
		helper.assertFalse(villager.hasCustomName(), "it looks like a name tag");
		helper.assertTrue(VillagerNames.of(helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(5, 1, 2))) != null, "the trader has no name");
		helper.assertTrue(VillagerNames.of(helper.spawn(EntityTypes.ZOMBIE_VILLAGER, new BlockPos(5, 1, 5))) == null, "a zombie has a name");

		var zombie = villager.convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(villager, false, false), mob -> {});
		helper.assertValueEqual(VillagerNames.of(zombie), name, "name of the zombie");
		var cured = zombie.convertTo(EntityTypes.VILLAGER, ConversionParams.single(zombie, false, false), mob -> {});
		helper.assertValueEqual(VillagerNames.of(cured), name, "name after the cure");

		cured.setCustomName(Component.literal("Bob"));
		helper.assertTrue(VillagerNames.of(cured) == null, "the name tag does not win");
		helper.succeed();
	}

	@GameTest
	public void lookingAtAChestTellsWhatIsInIt(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(3, 1, 3);
		helper.setBlock(pos, Blocks.CHEST);
		BlockPos place = helper.absolutePos(pos);
		player.setPos(Vec3.atBottomCenterOf(place.above()));
		ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		helper.assertTrue(MachineInfo.read(player, place).status().isPresent(), "it does not say that it is empty");

		var items = new net.minecraft.world.item.Item[] {Items.STONE, Items.DIRT, Items.BREAD, Items.EGG, Items.COAL, Items.STICK, Items.APPLE};
		for (int i = 0; i < items.length; i++) {
			chest.setItem(i, new ItemStack(items[i], 5));
		}
		chest.setItem(20, new ItemStack(Items.STONE, 64));
		LookReply reply = MachineInfo.read(player, place);
		helper.assertValueEqual(reply.items().size(), 5, "kinds");
		helper.assertValueEqual(reply.more(), 2, "other kinds");
		helper.assertValueEqual(reply.items().getFirst().count(), 69, "stone");

		player.setPos(Vec3.atBottomCenterOf(place.above(12)));
		helper.assertTrue(MachineInfo.read(player, place) == null, "a chest that is far away can be read");
		helper.succeed();
	}

	@GameTest
	public void lookingAtATreasureChestDoesNotMakeItsLoot(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = new BlockPos(3, 1, 3);
		helper.setBlock(pos, Blocks.CHEST);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(pos.above())));
		ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1);
		LookReply reply = MachineInfo.read(player, helper.absolutePos(pos));
		helper.assertTrue(reply.items().isEmpty() && reply.status().isPresent(), "it tells what is in it");
		helper.assertTrue(chest.getLootTable() != null, "the loot was made");
		helper.succeed();
	}

	@GameTest
	public void theMapKnowsFoundWaystonesAndOwnGraves(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		BlockPos pos = new BlockPos(2, 1, 2);
		helper.setBlock(pos, QolBlocks.WAYSTONE);
		BlockPos place = helper.absolutePos(pos);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 5))));
		helper.assertTrue(MapSync.marks(player).waystones().isEmpty(), "it knows a waystone that was not found");
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(place), Direction.UP, place, false);
		helper.getLevel().getBlockState(place).useWithoutItem(helper.getLevel(), player, hit);
		MapMarks marks = MapSync.marks(player);
		helper.assertTrue(marks.waystones().size() == 1 && marks.waystones().getFirst().place().pos().equals(place), "the waystone is missing");
		helper.setBlock(pos, Blocks.AIR);
		helper.assertTrue(MapSync.marks(player).waystones().isEmpty(), "the waystone is gone, but not on the map");

		player.getInventory().setItem(3, new ItemStack(Items.DIAMOND));
		Graves.bury(player, helper.getLevel());
		marks = MapSync.marks(player);
		helper.assertValueEqual(marks.graves().size(), 1, "graves");
		BlockPos grave = marks.graves().getFirst().pos();
		hit = new BlockHitResult(Vec3.atCenterOf(grave), Direction.UP, grave, false);
		helper.getLevel().getBlockState(grave).useWithoutItem(helper.getLevel(), player, hit);
		helper.assertTrue(MapSync.marks(player).graves().isEmpty(), "the grave was emptied, but is still on the map");
		helper.succeed();
	}
}
