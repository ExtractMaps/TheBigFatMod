package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.world.VeinMining;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WorldTests {
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		return player;
	}

	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}

	@GameTest
	public void ripeWheatIsHarvestedAndPlantedAgain(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.below(), Blocks.FARMLAND);
		CropBlock wheat = (CropBlock)Blocks.WHEAT;
		helper.setBlock(pos, wheat.getStateForAge(5));
		helper.assertTrue(rightClick(helper, player, pos) == InteractionResult.PASS, "unripe wheat was harvested");
		helper.setBlock(pos, wheat.getStateForAge(7));
		helper.assertTrue(rightClick(helper, player, pos).consumesAction(), "ripe wheat was not harvested");
		helper.assertTrue(helper.getBlockState(pos).equals(wheat.getStateForAge(0)), "it was not planted again");
		helper.assertValueEqual(dropped(helper, Items.WHEAT), 1, "wheat");
		helper.succeed();
	}

	@GameTest
	public void cocoaKeepsItsSide(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.east(), Blocks.JUNGLE_LOG);
		BlockState ripe = Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.EAST).setValue(CocoaBlock.AGE, 2);
		helper.setBlock(pos, ripe);
		rightClick(helper, player, pos);
		helper.assertTrue(helper.getBlockState(pos).equals(ripe.setValue(CocoaBlock.AGE, 0)), "found " + helper.getBlockState(pos));
		helper.assertValueEqual(dropped(helper, Items.COCOA_BEANS), 2, "cocoa beans");
		helper.succeed();
	}

	private static void tree(GameTestHelper helper) {
		for (int y = 1; y < 6; y++) {
			helper.setBlock(new BlockPos(3, y, 3), Blocks.OAK_LOG);
		}
		helper.setBlock(new BlockPos(4, 6, 4), Blocks.OAK_WOOD);
		helper.setBlock(new BlockPos(5, 5, 3), Blocks.BIRCH_LOG);
		helper.setBlock(new BlockPos(3, 6, 3), Blocks.OAK_LEAVES);
	}

	@GameTest
	public void theWholeTreeFalls(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		tree(helper);
		VeinMining.setOn(player, true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
		VeinMining.setOn(player, false);
		helper.assertValueEqual(dropped(helper, Items.OAK_LOG), 5, "logs");
		helper.assertValueEqual(dropped(helper, Items.OAK_WOOD), 1, "wood");
		helper.assertBlockPresent(Blocks.BIRCH_LOG, new BlockPos(5, 5, 3));
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 6, "damage of the axe");
		helper.succeed();
	}

	@GameTest
	public void switchedOffOrWithoutAnAxeOnlyOneLogFalls(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		tree(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
		VeinMining.setOn(player, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 2, 3)));
		VeinMining.setOn(player, false);
		helper.assertValueEqual(dropped(helper, Items.OAK_LOG), 2, "logs");
		helper.succeed();
	}

	@GameTest
	public void sneakingTakesOnlyOneLog(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		tree(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		VeinMining.setOn(player, true);
		player.setShiftKeyDown(true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
		VeinMining.setOn(player, false);
		helper.assertValueEqual(dropped(helper, Items.OAK_LOG), 1, "logs");
		helper.succeed();
	}

	@GameTest
	public void logHousesStayUp(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		tree(helper);
		helper.setBlock(new BlockPos(3, 6, 3), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		VeinMining.setOn(player, true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(3, 1, 3)));
		VeinMining.setOn(player, false);
		helper.assertValueEqual(dropped(helper, Items.OAK_LOG), 1, "logs");
		helper.succeed();
	}

	@GameTest
	public void aVeinIsMinedUntilTheToolIsAlmostBroken(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int x = 2; x < 6; x++) {
			helper.setBlock(new BlockPos(x, 2, 2), x % 2 == 0 ? Blocks.IRON_ORE : Blocks.DEEPSLATE_IRON_ORE);
			helper.setBlock(new BlockPos(x, 3, 2), Blocks.COAL_ORE);
		}
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
		VeinMining.setOn(player, true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 2, 2)));
		helper.assertValueEqual(dropped(helper, Items.RAW_IRON), 4, "raw iron");
		helper.assertValueEqual(dropped(helper, Items.COAL), 0, "coal");

		pickaxe.setDamageValue(pickaxe.getMaxDamage() - 3);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(2, 3, 2)));
		VeinMining.setOn(player, false);
		helper.assertValueEqual(dropped(helper, Items.COAL), 2, "coal");
		helper.assertTrue(player.getMainHandItem().is(Items.IRON_PICKAXE), "the pickaxe broke");
		helper.succeed();
	}

	@GameTest
	public void orbsJoinAndAreTakenAtOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Vec3 pos = helper.absoluteVec(new Vec3(4, 2, 4));
		for (int i = 0; i < 20; i++) {
			ExperienceOrb.award(helper.getLevel(), pos, 17);
		}
		List<ExperienceOrb> orbs = helper.getEntities(EntityTypes.EXPERIENCE_ORB);
		helper.assertValueEqual(orbs.size(), 1, "orbs");
		helper.assertValueEqual(orbs.getFirst().getValue(), 340, "value");
		int before = player.totalExperience;
		player.takeXpDelay = 2;
		orbs.getFirst().playerTouch(player);
		helper.assertValueEqual(player.totalExperience - before, 340, "experience");
		helper.assertTrue(orbs.getFirst().isRemoved(), "the orb is still there");
		helper.succeed();
	}
}
