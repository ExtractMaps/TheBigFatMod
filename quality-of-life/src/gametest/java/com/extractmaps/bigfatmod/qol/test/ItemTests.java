package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import com.extractmaps.bigfatmod.qol.backpack.BackpackMenu;
import com.extractmaps.bigfatmod.qol.grave.GraveBlockEntity;
import com.extractmaps.bigfatmod.qol.grave.GravestoneBlock;
import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.item.QolItems;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import com.extractmaps.bigfatmod.qol.trinket.WornUse;
import com.extractmaps.bigfatmod.qol.waystone.TravelRequest;
import com.extractmaps.bigfatmod.qol.waystone.Waystones;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ItemTests {
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		return player;
	}

	@GameTest
	public void trinketsWorkOnlyWhileWorn(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TrinketContainer worn = TrinketContainer.of(player);
		double before = player.getAttributeValue(Attributes.MAX_HEALTH);
		ItemStack necklace = new ItemStack(QolItems.AMETHYST_NECKLACE);
		helper.assertTrue(Trinkets.wear(player, necklace) && necklace.isEmpty(), "the necklace was not put on");
		helper.assertTrue(!Trinkets.wear(player, new ItemStack(QolItems.EMERALD_NECKLACE)), "two necklaces at once");
		worn.update(player);
		helper.assertValueEqual(player.getAttributeValue(Attributes.MAX_HEALTH), before + 2, "health");

		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
		worn.save(output);
		TrinketContainer loaded = new TrinketContainer();
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), output.buildResult()));
		helper.assertTrue(loaded.get(TrinketSlot.NECKLACE).is(QolItems.AMETHYST_NECKLACE), "the necklace was not saved");

		worn.clearContent();
		worn.update(player);
		helper.assertValueEqual(player.getAttributeValue(Attributes.MAX_HEALTH), before, "health without it");
		helper.succeed();
	}

	@GameTest
	public void aShiftClickWearsATrinket(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().setItem(0, new ItemStack(QolItems.COPPER_RING));
		player.getInventory().setItem(1, new ItemStack(QolItems.GOLD_RING));
		player.getInventory().setItem(2, new ItemStack(QolItems.DIAMOND_RING));
		for (int slot = 36; slot < 39; slot++) {
			player.inventoryMenu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
		}
		TrinketContainer worn = TrinketContainer.of(player);
		helper.assertTrue(worn.get(TrinketSlot.LEFT_RING).is(QolItems.COPPER_RING) && worn.get(TrinketSlot.RIGHT_RING).is(QolItems.GOLD_RING), "the rings are not worn");
		helper.assertValueEqual(player.getInventory().countItem(QolItems.DIAMOND_RING), 1, "third ring");
		player.inventoryMenu.clicked(47, 0, ContainerInput.QUICK_MOVE, player);
		helper.assertTrue(worn.get(TrinketSlot.LEFT_RING).isEmpty() && player.getInventory().countItem(QolItems.COPPER_RING) == 1, "the ring was not taken off");
		helper.succeed();
	}

	@GameTest
	public void aWornTrinketOfAnotherModCanBeUsed(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TrinketContainer worn = TrinketContainer.of(player);
		player.getInventory().setItem(0, new ItemStack(TestTrinket.item));
		worn.setItem(TrinketSlot.LEFT_RING.ordinal(), new ItemStack(QolItems.COPPER_RING));
		WornUse.useFirst(player);
		helper.assertValueEqual(player.experienceLevel, 0, "uses without wearing it");
		worn.setItem(TrinketSlot.RIGHT_RING.ordinal(), new ItemStack(TestTrinket.item));
		WornUse.useFirst(player);
		WornUse.useFirst(player);
		helper.assertValueEqual(player.experienceLevel, 1, "uses, with the second one during the cooldown");
		helper.succeed();
	}

	/** The tests put the nether star in the tag for rings. */
	@GameTest
	public void itemsOfOtherModsFitByTag(GameTestHelper helper) {
		ItemStack star = new ItemStack(Items.NETHER_STAR);
		helper.assertTrue(TrinketSlot.LEFT_RING.fits(star) && !TrinketSlot.BELT.fits(star) && !TrinketSlot.LEFT_RING.fits(new ItemStack(Items.STICK)), "the tag does not decide");
		helper.succeed();
	}

	@GameTest
	public void aBackpackKeepsItemsAndCantBeMovedWhileOpen(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = new ItemStack(QolItems.BACKPACK);
		player.getInventory().setItem(0, backpack);
		player.getInventory().setItem(1, new ItemStack(Items.DIAMOND, 5));
		player.getInventory().setItem(2, new ItemStack(QolItems.STEEL_BACKPACK));
		BackpackItem.openFirst(player);
		helper.assertTrue(player.containerMenu instanceof BackpackMenu, "it did not open");
		int hotbar = 18 + 27;
		player.containerMenu.clicked(hotbar + 1, 0, ContainerInput.QUICK_MOVE, player);
		player.containerMenu.clicked(hotbar + 2, 0, ContainerInput.QUICK_MOVE, player);
		ItemContainerContents contents = backpack.get(DataComponents.CONTAINER);
		helper.assertValueEqual(contents.nonEmptyItemCopyStream().mapToInt(ItemStack::getCount).sum(), 5, "items inside");

		player.containerMenu.clicked(hotbar, 0, ContainerInput.PICKUP, player);
		player.containerMenu.clicked(hotbar, 0, ContainerInput.THROW, player);
		player.containerMenu.clicked(5, 0, ContainerInput.SWAP, player);
		helper.assertTrue(player.getInventory().getItem(0) == backpack && player.containerMenu.getCarried().isEmpty(), "the open backpack was moved");

		player.getInventory().setItem(0, ItemStack.EMPTY);
		helper.assertTrue(!player.containerMenu.stillValid(player), "it stays open without the backpack");
		player.containerMenu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 0, "diamonds taken out of a backpack that is gone");
		helper.succeed();
	}

	@GameTest
	public void aGraveKeepsEverythingForItsOwner(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().setItem(7, new ItemStack(Items.DIAMOND, 5));
		player.getInventory().setItem(20, new ItemStack(Items.BREAD, 3));
		TrinketContainer.of(player).setItem(TrinketSlot.BELT.ordinal(), new ItemStack(QolItems.CLIMBING_BELT));
		player.die(helper.getLevel().damageSources().generic());

		BlockPos pos = BlockPos.betweenClosedStream(helper.getBounds()).map(BlockPos::immutable).filter(at -> helper.getLevel().getBlockState(at).is(QolBlocks.GRAVESTONE)).findFirst().orElse(null);
		helper.assertTrue(pos != null, "there is no grave");
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "items were dropped");
		helper.assertTrue(player.getInventory().isEmpty() && TrinketContainer.of(player).isEmpty(), "the player still has items");
		BlockState grave = helper.getLevel().getBlockState(pos);
		helper.assertTrue(grave.getValue(GravestoneBlock.FILLED) && grave.getDestroyProgress(player, helper.getLevel(), pos) == 0, "the grave can be broken");

		ServerPlayer thief = player(helper);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		grave.useWithoutItem(helper.getLevel(), thief, hit);
		helper.assertTrue(thief.getInventory().isEmpty() && helper.getLevel().getBlockEntity(pos) instanceof GraveBlockEntity, "someone else opened it");

		player.setHealth(20);
		player.getInventory().setItem(7, new ItemStack(Items.DIRT));
		grave.useWithoutItem(helper.getLevel(), player, hit);
		helper.assertTrue(player.getInventory().getItem(20).is(Items.BREAD) && player.getInventory().getItem(7).is(Items.DIRT), "wrong slots");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 5, "diamonds");
		helper.assertTrue(TrinketContainer.of(player).get(TrinketSlot.BELT).is(QolItems.CLIMBING_BELT), "the belt is not worn");
		helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "the grave is still there");
		helper.succeed();
	}

	@GameTest
	public void travelCostsLevelsAndNeedsAFoundWaystone(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos from = new BlockPos(1, 1, 3);
		BlockPos to = new BlockPos(6, 1, 6);
		helper.setBlock(from, QolBlocks.WAYSTONE);
		helper.setBlock(to, QolBlocks.WAYSTONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(to.below().relative(side), Blocks.STONE);
		}
		BlockPos start = helper.absolutePos(from);
		BlockPos end = helper.absolutePos(to);
		TravelRequest request = new TravelRequest(start, GlobalPos.of(helper.getLevel().dimension(), end));
		Vec3 before = player.position();
		player.giveExperienceLevels(3);
		Waystones.travel(player, request);
		helper.assertTrue(player.position().equals(before), "travelled to a waystone that was not found yet");

		helper.getLevel().getBlockState(end).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(end), Direction.UP, end, false));
		Waystones.travel(player, request);
		helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(end)) < 1.5, "did not travel, is at " + player.position());
		helper.assertValueEqual(player.experienceLevel, 2, "levels");

		player.giveExperienceLevels(-2);
		player.snapTo(before);
		Waystones.travel(player, request);
		helper.assertTrue(player.position().equals(before), "travelled without levels");
		helper.succeed();
	}
}
