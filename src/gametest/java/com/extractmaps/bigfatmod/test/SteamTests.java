package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.fluid.PumpBlock;
import com.extractmaps.bigfatmod.fluid.TankBlockEntity;
import com.extractmaps.bigfatmod.fluid.ValveBlock;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlock;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlockEntity;
import com.extractmaps.bigfatmod.steam.Mould;
import com.extractmaps.bigfatmod.steam.StationBlockEntity;
import com.extractmaps.bigfatmod.steam.SteamEngineBlock;
import com.extractmaps.bigfatmod.steam.SteamEngineBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlock;
import com.extractmaps.bigfatmod.tech.ShaftBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class SteamTests {
	private static final long BUCKET = FluidConstants.BUCKET;
	private static final BlockPos CORNER = new BlockPos(1, 2, 1);

	private static StationBlockEntity station(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, StationBlockEntity.class);
	}

	private static long insert(GameTestHelper helper, BlockPos pos, Fluid fluid, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.NORTH).insert(FluidVariant.of(fluid), amount, transaction);
			transaction.commit();
			return inserted;
		}
	}

	private static long stored(GameTestHelper helper, BlockPos pos, Fluid fluid) {
		long amount = 0;
		for (var view : FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.NORTH).nonEmptyViews()) {
			amount += view.getResource().isOf(fluid) ? view.getAmount() : 0;
		}
		return amount;
	}

	private static void buildBoiler(GameTestHelper helper, int height) {
		for (BlockPos pos : BlockPos.betweenClosed(CORNER, CORNER.offset(2, height - 1, 2))) {
			helper.setBlock(pos, ModBlocks.BOILER_CASING);
		}
	}

	private static void assertFormed(GameTestHelper helper, boolean formed) {
		helper.assertTrue(helper.getBlockEntity(CORNER, BoilerCasingBlockEntity.class).isFormed() == formed, "the boiler should " + (formed ? "" : "not ") + "be complete");
	}

	@GameTest
	public void boilerOnlyFormsAsASolidBoxAndKeepsItsWater(GameTestHelper helper) {
		buildBoiler(helper, 2);
		assertFormed(helper, true);
		helper.assertTrue(insert(helper, CORNER.offset(2, 1, 2), Fluids.WATER, 100 * BUCKET) == 8 * BUCKET, "two layers should hold 8 buckets");
		helper.assertTrue(insert(helper, CORNER, Fluids.LAVA, BUCKET) == 0, "a boiler should refuse lava");

		BlockPos extra = CORNER.offset(1, 2, 1);
		helper.setBlock(extra, ModBlocks.BOILER_CASING);
		assertFormed(helper, false);
		helper.assertTrue(insert(helper, CORNER, Fluids.WATER, BUCKET) == 0, "loose casings should hold nothing");
		buildBoiler(helper, 3);
		assertFormed(helper, true);
		helper.assertTrue(helper.getBlockState(extra).getValue(BoilerCasingBlock.PART) == BoilerCasingBlock.Part.TOP, "the top does not look like one");
		helper.assertTrue(stored(helper, CORNER, Fluids.WATER) == 8 * BUCKET, "the water got lost when the boiler grew");

		helper.destroyBlock(CORNER.offset(1, 0, 1));
		assertFormed(helper, false);
		helper.succeed();
	}

	@GameTest(maxTicks = 300)
	public void twoFireboxesRunOneEngine(GameTestHelper helper) {
		buildBoiler(helper, 2);
		insert(helper, CORNER, Fluids.WATER, 2 * BUCKET);
		for (int x = 0; x < 2; x++) {
			BlockPos firebox = CORNER.offset(x, -1, 0);
			helper.setBlock(firebox, ModBlocks.FIREBOX);
			station(helper, firebox).setItem(0, new ItemStack(Items.COAL, 2));
		}

		// Steam leaves at the side and goes through two pipes and a corner into the engine.
		helper.setBlock(CORNER.offset(3, 0, 1), ModBlocks.FLUID_PIPE);
		helper.setBlock(CORNER.offset(4, 0, 1), ModBlocks.FLUID_PIPE);
		BlockPos engine = CORNER.offset(4, 0, 2);
		helper.setBlock(engine, ModBlocks.STEAM_ENGINE.defaultBlockState().setValue(SteamEngineBlock.FACING, Direction.UP));
		BlockPos shaft = engine.above();
		helper.setBlock(shaft, ModBlocks.SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS, Direction.Axis.Y));
		helper.runAtTickTime(250, () -> {
			float speed = helper.getBlockEntity(shaft, RotationBlockEntity.class).speed();
			helper.assertTrue(speed == SteamEngineBlockEntity.SPEED, "the engine turns at " + speed);
			long water = stored(helper, CORNER, Fluids.WATER);
			helper.assertTrue(water < 2 * BUCKET && water > BUCKET, "used a strange amount of water, left: " + water);
			helper.assertTrue(station(helper, CORNER.below()).getItem(0).getCount() == 1, "one coal should still be burning");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void fireboxSavesFuelWhenNothingNeedsHeat(GameTestHelper helper) {
		helper.setBlock(CORNER, ModBlocks.FIREBOX);
		station(helper, CORNER).setItem(0, new ItemStack(Items.COAL));
		helper.setBlock(CORNER.above(), ModBlocks.CRUCIBLE);
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(station(helper, CORNER).getItem(0).getCount() == 1, "the coal burned for nothing");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void pumpFillsATankThroughAnOpenValveOnly(GameTestHelper helper) {
		BlockPos water = new BlockPos(1, 2, 3);
		for (Direction side : Direction.values()) {
			helper.setBlock(water.relative(side), Blocks.STONE);
		}
		helper.setBlock(water, Blocks.WATER);
		BlockPos pump = water.east();
		helper.setBlock(pump, ModBlocks.PUMP.defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
		BlockPos crank = pump.above();
		helper.setBlock(crank, ModBlocks.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.UP));
		helper.setBlock(pump.east(1), ModBlocks.FLUID_PIPE);
		BlockPos valve = pump.east(2);
		helper.setBlock(valve, ModBlocks.VALVE.defaultBlockState().setValue(ValveBlock.AXIS, Direction.Axis.X));
		helper.setBlock(pump.east(3), ModBlocks.FLUID_PIPE);
		BlockPos tank = pump.east(4);
		helper.setBlock(tank, ModBlocks.TANK);
		helper.setBlock(tank.above(), ModBlocks.TANK);
		helper.useBlock(valve);
		for (int t = 1; t < 120; t += 4) {
			helper.runAtTickTime(t, () -> helper.useBlock(crank));
		}
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(stored(helper, tank, Fluids.WATER) == 0, "water went through the closed valve");
			helper.useBlock(valve);
		});
		helper.runAtTickTime(100, () -> {
			long amount = stored(helper, tank.above(), Fluids.WATER);
			helper.assertTrue(amount > 2 * BUCKET && amount < 4 * BUCKET, "3 seconds of pumping gave " + amount);
			helper.assertTrue(helper.getBlockState(water).getFluidState().isSource(), "the water source is gone");
			helper.setBlock(valve.above(), Blocks.REDSTONE_BLOCK);
			helper.assertFalse(helper.getBlockState(valve).getValue(ValveBlock.OPEN), "redstone should close the valve");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void stackedTanksAreOneAndBucketsFillThem(GameTestHelper helper) {
		BlockPos low = CORNER;
		helper.setBlock(low, ModBlocks.TANK);
		helper.setBlock(low.above(), ModBlocks.TANK);
		helper.assertTrue(insert(helper, low.above(), ModFluids.STEAM, 20 * BUCKET) == 16 * BUCKET, "two tanks should hold 16 buckets");
		helper.assertTrue(insert(helper, low, Fluids.WATER, BUCKET) == 0, "two fluids in one tank");

		BlockPos other = low.east(3);
		helper.setBlock(other.above(), ModBlocks.TANK);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		helper.useBlock(other.above(), player);
		helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "the bucket should be empty");
		helper.assertTrue(stored(helper, other.above(), Fluids.WATER) == BUCKET, "the tank should hold a bucket");
		helper.setBlock(other, ModBlocks.TANK);
		helper.runAtTickTime(30, () -> {
			helper.assertTrue(helper.getBlockEntity(other, TankBlockEntity.class).shownFill() == 0.125F, "the water did not sink to the lower tank");
			helper.assertTrue(helper.getBlockEntity(other.above(), TankBlockEntity.class).shownFill() == 0.0F, "the upper tank kept water");
			helper.succeed();
		});
	}

	private static void buildForge(GameTestHelper helper, Mould mould, ItemStack... items) {
		helper.setBlock(CORNER, ModBlocks.FIREBOX);
		station(helper, CORNER).setItem(0, new ItemStack(Items.CHARCOAL, 4));
		helper.setBlock(CORNER.above(), ModBlocks.CRUCIBLE);
		for (int i = 0; i < items.length; i++) {
			station(helper, CORNER.above()).setItem(i, items[i]);
		}
		BlockPos table = CORNER.above().east();
		helper.setBlock(table, ModBlocks.CASTING_TABLE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		station(helper, table).createMenu(1, player.getInventory(), player).clickMenuButton(player, mould.ordinal());
	}

	private static void expectCast(GameTestHelper helper, Item item, int count) {
		helper.succeedWhen(() -> {
			ItemStack output = station(helper, CORNER.above().east()).getItem(0);
			helper.assertTrue(output.is(item) && output.getCount() == count, "cast " + output + ", expected " + count + " " + item);
			helper.assertTrue(station(helper, CORNER.above()).isEmpty(), "something was left over");
		});
	}

	@GameTest(maxTicks = 500)
	public void ironAndCoalDustBecomeSteelPlates(GameTestHelper helper) {
		buildForge(helper, Mould.PLATE, new ItemStack(Items.IRON_INGOT, 3), new ItemStack(ModItems.COAL_DUST, 3));
		expectCast(helper, ModItems.STEEL_PLATE, 3);
	}

	@GameTest(maxTicks = 600)
	public void copperAndTinBecomeBronzeGears(GameTestHelper helper) {
		buildForge(helper, Mould.GEAR, new ItemStack(Items.COPPER_INGOT, 3), new ItemStack(ModItems.TIN_INGOT));
		expectCast(helper, ModItems.BRONZE_GEAR, 2);
	}

	@GameTest(maxTicks = 200)
	public void metalIsSharedOutInWholeIngots(GameTestHelper helper) {
		buildForge(helper, Mould.INGOT, new ItemStack(ModItems.BRONZE_GEAR, 1));
		helper.setBlock(CORNER.above().west(), ModBlocks.CASTING_TABLE);
		helper.runAtTickTime(190, () -> {
			helper.assertTrue(station(helper, CORNER.above().west()).getItem(0).getCount() == 1, "the left table got nothing");
			helper.assertTrue(station(helper, CORNER.above().east()).getItem(0).getCount() == 1, "the right table got nothing");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void steamHammerPressesAWholeStackAtOnce(GameTestHelper helper) {
		helper.setBlock(CORNER, ModBlocks.STEAM_HAMMER);
		station(helper, CORNER).setItem(0, new ItemStack(ModItems.STEEL_INGOT, 64));
		helper.assertTrue(insert(helper, CORNER, ModFluids.STEAM, 3 * BUCKET) == 3 * BUCKET, "no room for steam");
		helper.assertTrue(station(helper, CORNER).progress() < 0.0F, "an idle hammer has no progress");
		helper.runAtTickTime(30, () -> {
			float progress = station(helper, CORNER).progress();
			helper.assertTrue(progress > 0.3F && progress < 0.7F, "halfway the progress is " + progress);
		});
		helper.runAtTickTime(80, () -> {
			helper.assertTrue(station(helper, CORNER).progress() < 0.0F, "still has progress with nothing to press");
			ItemStack output = station(helper, CORNER).getItem(1);
			helper.assertTrue(output.is(ModItems.STEEL_PLATE) && output.getCount() == 64, "pressed " + output);
			helper.assertTrue(stored(helper, CORNER, ModFluids.STEAM) == BUCKET, "one strike should use 2 buckets");
			helper.succeed();
		});
	}
}
