package com.extractmaps.bigfatmod.test;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SugarCaneBlock;
import com.extractmaps.bigfatmod.gen.MeteorCompassItem;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.DeviceStatus;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Solar panels, the resonance generator, the growth accelerator, the laser drill and the meteor compass. */
public class BatchTwoTests {
	private static final BlockPos POS = new BlockPos(3, 2, 3);

	private static DeviceBlockEntity device(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, DeviceBlockEntity.class);
	}

	private static void press(GameTestHelper helper, BlockPos pos, int button) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		device(helper, pos).createMenu(1, player.getInventory(), player).clickMenuButton(player, button);
	}

	private static void assertStatus(GameTestHelper helper, BlockPos pos, DeviceStatus status) {
		helper.assertTrue(device(helper, pos).deviceStatus() == status, "status is " + device(helper, pos).deviceStatus() + ", expected " + status);
	}

	private static void time(GameTestHelper helper, String time) {
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set " + time);
	}

	/** One test for day and night, since all tests share the same sky. */
	@GameTest(maxTicks = 400)
	public void solarPanelsJoinAndWorkByDay(GameTestHelper helper) {
		time(helper, "noon");
		BlockPos[] panels = {POS, POS.east(), POS.east().south()};
		for (BlockPos pos : panels) {
			helper.setBlock(pos, ModBlocks.SOLAR_PANEL);
		}

		BlockPos apart = POS.west(2);
		helper.setBlock(apart, ModBlocks.SOLAR_PANEL);
		helper.runAtTickTime(60, () -> {
			helper.assertBlockProperty(POS, BlockStateProperties.EAST, true);
			helper.assertBlockProperty(POS, BlockStateProperties.WEST, false);
			for (BlockPos pos : panels) {
				assertStatus(helper, pos, DeviceStatus.WORKING);
				helper.assertTrue(device(helper, pos).capacity() == 12_000, "a joined panel holds up to " + device(helper, pos).capacity());
			}

			helper.assertTrue(device(helper, apart).capacity() == 4_000, "the single panel joined the others");
			long group = device(helper, POS).stored();
			long single = device(helper, apart).stored();
			helper.runAfterDelay(20, () -> {
				long madeGroup = device(helper, POS).stored() - group;
				long madeSingle = device(helper, apart).stored() - single;
				helper.assertTrue(madeSingle == 160, "one panel made " + madeSingle + " in a second");
				helper.assertTrue(madeGroup == 480, "three panels made " + madeGroup + " in a second");
				// The rest has to manage without the one that was taken away, whoever led.
				helper.setBlock(POS, Blocks.AIR);
				helper.setBlock(apart.above(), Blocks.STONE);
				helper.setBlock(POS.east(2), ModBlocks.CRUSHER);
			});
		});
		helper.runAtTickTime(200, () -> {
			assertStatus(helper, panels[1], DeviceStatus.WORKING);
			assertStatus(helper, panels[2], DeviceStatus.WORKING);
			helper.assertTrue(device(helper, panels[1]).capacity() == 8_000, "two panels hold up to " + device(helper, panels[1]).capacity());
			helper.assertTrue(device(helper, POS.east(2)).stored() > 0, "the crusher got no power");
			time(helper, "midnight");
		});
		helper.runAtTickTime(240, () -> {
			assertStatus(helper, panels[1], DeviceStatus.NO_SUN);
			time(helper, "noon");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void onlyOneResonanceGeneratorWorksInAGroup(GameTestHelper helper) {
		BlockPos second = POS.east(2);
		BlockPos apart = POS.west(2);
		helper.setBlock(POS, ModBlocks.RESONANCE_GENERATOR);
		helper.setBlock(POS.east(), ModBlocks.LARGE_BATTERY);
		helper.setBlock(second, ModBlocks.RESONANCE_GENERATOR);
		helper.setBlock(apart, ModBlocks.RESONANCE_GENERATOR);
		helper.runAtTickTime(50, () -> {
			DeviceStatus first = device(helper, POS).deviceStatus();
			DeviceStatus other = device(helper, second).deviceStatus();
			helper.assertTrue((first == DeviceStatus.WORKING) != (other == DeviceStatus.WORKING) && (first == DeviceStatus.NOT_ALONE) != (other == DeviceStatus.NOT_ALONE), first + " and " + other);
			assertStatus(helper, apart, DeviceStatus.WORKING);
			long stored = device(helper, POS.east()).stored();
			helper.runAfterDelay(20, () -> {
				long made = device(helper, POS.east()).stored() - stored;
				helper.assertTrue(made == 200, "the battery got " + made + " in a second");
				helper.setBlock(first == DeviceStatus.WORKING ? POS : second, Blocks.AIR);
			});
			helper.runAfterDelay(60, () -> {
				assertStatus(helper, first == DeviceStatus.WORKING ? second : POS, DeviceStatus.WORKING);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 1300)
	public void acceleratorHelpsPlantsUntilTheyAreGrown(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.GROWTH_ACCELERATOR);
		helper.runAtTickTime(10, () -> {
			assertStatus(helper, POS, DeviceStatus.IDLE);
			helper.setBlock(POS.east().below(), Blocks.FARMLAND);
			helper.setBlock(POS.east(), Blocks.WHEAT);
			helper.setBlock(POS.east().above(), Blocks.GLOWSTONE);
			// Every chance makes a cane older, so it can't be unlucky the way a crop can.
			helper.setBlock(POS.west().below(), Blocks.DIRT);
			helper.setBlock(POS.west().below().north(), Blocks.WATER);
			helper.setBlock(POS.west(), Blocks.SUGAR_CANE);
		});
		helper.runAtTickTime(20, () -> {
			assertStatus(helper, POS, DeviceStatus.NO_POWER);
			helper.setBlock(POS.below(), ModBlocks.CREATIVE_BATTERY);
		});
		helper.runAtTickTime(40, () -> assertStatus(helper, POS, DeviceStatus.WORKING));
		// Without the machine, a plant gets about one chance in this time. With it, about six.
		helper.runAtTickTime(1280, () -> {
			BlockState cane = helper.getBlockState(POS.west());
			helper.assertTrue(cane.is(Blocks.SUGAR_CANE) && cane.getValue(SugarCaneBlock.AGE) > 0, "the cane did not get older: " + cane);
			helper.setBlock(POS.west(), Blocks.AIR);
			helper.setBlock(POS.east(), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
			helper.runAfterDelay(5, () -> {
				assertStatus(helper, POS, DeviceStatus.IDLE);
				helper.succeed();
			});
		});
	}

	private static int count(GameTestHelper helper, net.minecraft.world.item.Item item) {
		return device(helper, POS).countItem(item);
	}

	@GameTest(maxTicks = 700)
	public void drillTakesOresAndFillsTheHoles(GameTestHelper helper) {
		BlockPos[] ores = {POS.below(), POS.below().east(2), POS.below(2).south(2)};
		Block[] blocks = {Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.COAL_ORE};
		for (int i = 0; i < ores.length; i++) {
			helper.setBlock(ores[i], blocks[i]);
		}

		helper.setBlock(POS.below().west(), Blocks.COBBLESTONE);
		helper.setBlock(POS, ModBlocks.LASER_DRILL);
		helper.setBlock(POS.above(), ModBlocks.CREATIVE_BATTERY);
		helper.runAtTickTime(60, () -> {
			helper.assertBlockPresent(Blocks.STONE, ores[0]);
			helper.assertBlockPresent(Blocks.DEEPSLATE, ores[1]);
			helper.assertBlockPresent(Blocks.STONE, ores[2]);
			helper.assertBlockPresent(Blocks.COBBLESTONE, POS.below().west());
			helper.assertTrue(count(helper, Items.DIAMOND) == 1 && count(helper, Items.RAW_IRON) == 1 && count(helper, Items.COAL) == 1, "the drill did not get the ores");
			// Nothing else is allowed in, and a full drill waits.
			device(helper, POS).clearContent();
			for (int slot = 0; slot < 9; slot++) {
				device(helper, POS).setItem(slot, new ItemStack(Items.DIRT, 64));
			}

			helper.setBlock(ores[0], Blocks.DIAMOND_ORE);
			press(helper, POS, DeviceMenu.BUTTON_CHOICE);
			press(helper, POS, DeviceMenu.BUTTON_CHOICE);
			press(helper, POS, DeviceMenu.BUTTON_CHOICE);
		});
		helper.runAtTickTime(100, () -> {
			assertStatus(helper, POS, DeviceStatus.OUTPUT_FULL);
			device(helper, POS).setItem(4, ItemStack.EMPTY);
		});
		helper.runAtTickTime(110, () -> helper.assertTrue(count(helper, Items.DIAMOND) == 1, "the diamond was lost"));
		helper.succeedWhen(() -> assertStatus(helper, POS, DeviceStatus.DONE));
	}

	@GameTest(maxTicks = 200)
	public void drillCanTakeEverything(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.COBBLESTONE);
		helper.setBlock(POS.below().east(), Blocks.CHEST);
		helper.setBlock(POS.below().west(), Blocks.BEDROCK);
		helper.setBlock(POS, ModBlocks.LASER_DRILL);
		press(helper, POS, DeviceMenu.BUTTON_WHAT);
		helper.setBlock(POS.above(), ModBlocks.CREATIVE_BATTERY);
		helper.runAtTickTime(60, () -> {
			helper.assertBlockPresent(Blocks.AIR, POS.below());
			helper.assertBlockPresent(Blocks.CHEST, POS.below().east());
			helper.assertBlockPresent(Blocks.BEDROCK, POS.below().west());
			helper.assertTrue(count(helper, Items.COBBLESTONE) == 1, "the drill did not take the cobblestone");
			helper.setBlock(POS, Blocks.AIR);
			helper.succeed();
		});
	}

	@GameTest
	public void compassFindsAPlaceAndCanMoveOn(GameTestHelper helper) {
		ItemStack compass = new ItemStack(ModItems.METEOR_COMPASS);
		BlockPos here = helper.absolutePos(POS);
		MeteorCompassItem.update(compass, helper.getLevel(), here);
		BlockPos first = MeteorCompassItem.target(compass);
		helper.assertTrue(first != null, "no target");
		// Flat worlds have no meteorites, so this one turns out to be empty once the player is there.
		helper.getLevel().getChunk(first);
		MeteorCompassItem.update(compass, helper.getLevel(), first);
		BlockPos second = MeteorCompassItem.target(compass);
		helper.assertTrue(second != null && !second.equals(first), "still points to an empty place");
		helper.succeed();
	}
}
