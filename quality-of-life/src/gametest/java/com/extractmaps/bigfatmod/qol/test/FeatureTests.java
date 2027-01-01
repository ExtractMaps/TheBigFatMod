package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.MachineInfo;
import com.extractmaps.bigfatmod.qol.sort.Sorting;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

public class FeatureTests {
	@GameTest
	public void chestsAreSortedAndNothingIsLost(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		SimpleContainer chest = new SimpleContainer(27);
		chest.setItem(3, new ItemStack(Items.STONE, 40));
		chest.setItem(5, new ItemStack(Items.BREAD, 10));
		chest.setItem(9, new ItemStack(Items.STONE, 40));
		chest.setItem(11, new ItemStack(Items.NETHERITE_SWORD));
		chest.setItem(20, new ItemStack(Items.IRON_SWORD));
		chest.setItem(26, new ItemStack(Items.ENDER_PEARL, 16));
		chest.setItem(0, new ItemStack(Items.ENDER_PEARL, 3));
		ChestMenu menu = ChestMenu.threeRows(7, player.getInventory(), chest);
		player.containerMenu = menu;

		Sorting.sort(player, 8, false);
		check(helper, chest.getItem(3), Items.STONE, 40);

		Sorting.sort(player, 7, false);
		check(helper, chest.getItem(0), Items.NETHERITE_SWORD, 1);
		check(helper, chest.getItem(1), Items.IRON_SWORD, 1);
		helper.assertValueEqual(chest.countItem(Items.STONE), 80, "stone");
		helper.assertValueEqual(chest.countItem(Items.ENDER_PEARL), 19, "pearls");
		helper.assertValueEqual(chest.countItem(Items.BREAD), 10, "bread");
		int used = 0;
		for (ItemStack stack : chest) {
			used += stack.isEmpty() ? 0 : 1;
			helper.assertTrue(stack.getCount() <= stack.getMaxStackSize(), "too many in one slot");
		}
		helper.assertValueEqual(used, 7, "used slots");
		for (int i = 0; i < used; i++) {
			helper.assertFalse(chest.getItem(i).isEmpty(), "gap at " + i);
		}
		helper.succeed();
	}

	@GameTest
	public void onlyMatchingItemsAreMovedAndTheHotbarStays(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Inventory own = player.getInventory();
		own.clearContent();
		own.setItem(0, new ItemStack(Items.STONE, 5));
		own.setItem(12, new ItemStack(Items.STONE, 30));
		own.setItem(13, new ItemStack(Items.DIAMOND, 2));
		SimpleContainer chest = new SimpleContainer(27);
		chest.setItem(4, new ItemStack(Items.STONE, 50));
		player.containerMenu = ChestMenu.threeRows(7, own, chest);

		Sorting.deposit(player, 7);
		helper.assertValueEqual(chest.countItem(Items.STONE), 80, "stone in the chest");
		check(helper, own.getItem(0), Items.STONE, 5);
		check(helper, own.getItem(13), Items.DIAMOND, 2);
		helper.assertTrue(own.getItem(12).isEmpty(), "the stone is still there");

		own.setItem(30, new ItemStack(Items.IRON_SWORD));
		Sorting.sort(player, 7, true);
		check(helper, own.getItem(0), Items.STONE, 5);
		check(helper, own.getItem(9), Items.IRON_SWORD, 1);
		check(helper, own.getItem(10), Items.DIAMOND, 2);
		helper.succeed();
	}

	@GameTest
	public void machinesAreNotSorted(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.assertTrue(Sorting.storageSlots(new DispenserMenu(3, player.getInventory())).isEmpty(), "a dispenser can be sorted");
		helper.assertTrue(Sorting.storageSlots(player.inventoryMenu).isEmpty(), "the crafting slots can be sorted");
		helper.assertValueEqual(Sorting.ownSlots(player.inventoryMenu).size(), 27, "slots of the inventory");
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void theProgressOfAFurnaceIsRead(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
		helper.assertTrue(MachineInfo.read(furnace).progress() < 0, "an empty furnace has progress");
		furnace.setItem(0, new ItemStack(Items.RAW_IRON, 4));
		furnace.setItem(1, new ItemStack(Items.COAL));
		helper.runAfterDelay(50, () -> {
			LookReply reply = MachineInfo.read(furnace);
			helper.assertTrue(reply.progress() > 0.15F && reply.progress() < 0.35F, "progress is " + reply.progress());
			helper.succeed();
		});
	}

	private static void check(GameTestHelper helper, ItemStack stack, net.minecraft.world.item.Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "found " + stack + " instead of " + count + " " + item);
	}
}
