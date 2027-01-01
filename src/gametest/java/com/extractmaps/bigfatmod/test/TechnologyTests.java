package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.steam.CastingRecipe;
import com.extractmaps.bigfatmod.tech.BeltBlock;
import com.extractmaps.bigfatmod.tech.DrillBlock;
import com.extractmaps.bigfatmod.tech.HandCrankBlock;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.extractmaps.bigfatmod.tech.HatchBlock;
import com.extractmaps.bigfatmod.tech.SawBlock;
import com.extractmaps.bigfatmod.tech.ShaftBlock;
import com.extractmaps.bigfatmod.tech.TapperBlock;
import com.extractmaps.bigfatmod.tech.TapperBlockEntity;
import com.extractmaps.bigfatmod.tech.WaterWheelBlock;
import com.extractmaps.bigfatmod.tech.WaterWheelBlockEntity;
import com.extractmaps.bigfatmod.tech.WindmillHubBlock;
import com.extractmaps.bigfatmod.tech.WindmillHubBlockEntity;
import com.extractmaps.bigfatmod.tech.WindmillSailBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.GenerationStep;

public class TechnologyTests {
	private static final BlockPos MILL = new BlockPos(2, 1, 2);

	private static final BlockPos WHEEL = new BlockPos(3, 3, 3);
	private static final int INPUT = 0;
	private static final int OUTPUT = 1;
	private static final int FIRST_HOTBAR_SLOT = 29;

	private static RotationBlockEntity rotation(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, RotationBlockEntity.class);
	}

	private static ProcessingBlockEntity millstone(GameTestHelper helper) {
		return helper.getBlockEntity(MILL, ProcessingBlockEntity.class);
	}

	/** Millstone, two shafts on top of it, and a crank on top of those. Returns the crank's position. */
	private static BlockPos buildMill(GameTestHelper helper) {
		helper.setBlock(MILL, ModBlocks.MILLSTONE);
		helper.setBlock(MILL.above(1), ModBlocks.SHAFT);
		helper.setBlock(MILL.above(2), ModBlocks.SHAFT);
		helper.setBlock(MILL.above(3), ModBlocks.HAND_CRANK);
		return MILL.above(3);
	}

	private static void keepTurning(GameTestHelper helper, BlockPos crank, int ticks) {
		for (int t = 1; t < ticks; t += 4) {
			helper.runAtTickTime(t, () -> helper.useBlock(crank));
		}
	}

	private static void assertSpeed(GameTestHelper helper, BlockPos pos, float expected) {
		float speed = rotation(helper, pos).speed();
		helper.assertTrue(speed == expected, "speed at " + pos + " is " + speed + ", expected " + expected);
	}

	@GameTest(maxTicks = 60)
	public void crankTurnsTheLineAndStopsWhenLetGo(GameTestHelper helper) {
		BlockPos crank = buildMill(helper);
		helper.runAtTickTime(2, () -> assertSpeed(helper, MILL, 0));
		helper.runAtTickTime(5, () -> helper.useBlock(crank));
		helper.runAtTickTime(8, () -> {
			for (int i = 0; i <= 3; i++) {
				assertSpeed(helper, MILL.above(i), HandCrankBlockEntity.SPEED);
			}
			long now = helper.getLevel().getGameTime();
			helper.assertTrue(rotation(helper, crank).angle(now) == rotation(helper, MILL).angle(now), "angles differ");
		});
		helper.runAtTickTime(25, () -> {
			assertSpeed(helper, crank, 0);
			assertSpeed(helper, MILL, 0);
			helper.assertTrue(Math.abs(rotation(helper, MILL).angle(helper.getLevel().getGameTime())) > 1, "the millstone jumped back to its start");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void brokenShaftStopsTheMillstoneAndRepairStartsIt(GameTestHelper helper) {
		BlockPos crank = buildMill(helper);
		keepTurning(helper, crank, 40);
		helper.runAtTickTime(10, () -> helper.destroyBlock(MILL.above()));
		helper.runAtTickTime(14, () -> {
			assertSpeed(helper, MILL, 0);
			assertSpeed(helper, crank, HandCrankBlockEntity.SPEED);
			helper.setBlock(MILL.above(), ModBlocks.SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
		});
		helper.runAtTickTime(18, () -> {
			assertSpeed(helper, MILL, 0);
			helper.setBlock(MILL.above(), ModBlocks.SHAFT.defaultBlockState());
		});
		helper.runAtTickTime(22, () -> {
			assertSpeed(helper, MILL, HandCrankBlockEntity.SPEED);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void twoMillstonesOverloadOneCrankButNotTwo(GameTestHelper helper) {
		// From below: crank, millstone, millstone, crank.
		BlockPos lower = MILL;
		BlockPos upper = MILL.above();
		BlockPos below = MILL.below();
		BlockPos above = MILL.above(2);
		helper.setBlock(below, ModBlocks.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.DOWN));
		helper.setBlock(lower, ModBlocks.MILLSTONE);
		helper.setBlock(upper, ModBlocks.MILLSTONE);
		helper.setBlock(above, ModBlocks.HAND_CRANK);
		keepTurning(helper, below, 30);
		helper.runAtTickTime(8, () -> {
			assertSpeed(helper, upper, 0);
			helper.assertTrue(rotation(helper, upper).isOverloaded(), "should be overloaded");
			helper.useBlock(above);
		});
		helper.runAtTickTime(11, () -> {
			assertSpeed(helper, upper, HandCrankBlockEntity.SPEED);
			assertSpeed(helper, lower, HandCrankBlockEntity.SPEED);
			helper.assertFalse(rotation(helper, upper).isOverloaded(), "should not be overloaded");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void millstoneGrindsOreFromItsScreen(GameTestHelper helper) {
		BlockPos crank = buildMill(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RAW_IRON, 2));
		AbstractContainerMenu menu = millstone(helper).createMenu(1, player.getInventory(), player);
		menu.quickMoveStack(player, FIRST_HOTBAR_SLOT);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the ore did not move into the millstone");
		helper.assertTrue(millstone(helper).getItem(INPUT).getCount() == 2, "the ore is not in the input slot");
		keepTurning(helper, crank, 230);
		helper.runAtTickTime(90, () -> helper.assertTrue(millstone(helper).getItem(OUTPUT).isEmpty(), "done too early"));
		helper.runAtTickTime(230, () -> {
			ItemStack output = millstone(helper).getItem(OUTPUT);
			helper.assertTrue(output.is(ModItems.IRON_DUST) && output.getCount() >= 2 && output.getCount() <= 4, "unexpected output " + output);
			helper.assertTrue(millstone(helper).getItem(INPUT).isEmpty(), "input left over");
			int ground = output.getCount();
			menu.quickMoveStack(player, OUTPUT);
			helper.assertTrue(player.getInventory().countItem(ModItems.IRON_DUST) == ground, "dust not handed over");
			helper.assertTrue(millstone(helper).isEmpty(), "millstone should be empty");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void millstoneRefusesItemsItCannotGrind(GameTestHelper helper) {
		buildMill(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 3));
		AbstractContainerMenu menu = millstone(helper).createMenu(1, player.getInventory(), player);
		menu.quickMoveStack(player, FIRST_HOTBAR_SLOT);
		helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 3 && millstone(helper).isEmpty(), "diamonds went in");
		helper.assertFalse(menu.getSlot(INPUT).mayPlace(new ItemStack(Items.DIAMOND)), "diamonds can be dropped in the input slot");
		helper.assertFalse(menu.getSlot(OUTPUT).mayPlace(new ItemStack(Items.RAW_IRON)), "items can be dropped in the output slot");
		helper.succeed();
	}

	/** A basin that keeps the water in, and a wheel with its axis along X in the middle. */
	private static void buildWheel(GameTestHelper helper) {
		for (int a = 0; a < 8; a++) {
			for (int b = 0; b < 8; b++) {
				helper.setBlock(new BlockPos(a, 0, b), Blocks.STONE);
				if (a == 0 || a == 7 || b == 0 || b == 7) {
					helper.setBlock(new BlockPos(a, 1, b), Blocks.STONE);
					helper.setBlock(new BlockPos(a, 2, b), Blocks.STONE);
				}
			}
		}
		helper.setBlock(WHEEL, ModBlocks.WATER_WHEEL.defaultBlockState().setValue(WaterWheelBlock.AXIS, Direction.Axis.X));
	}

	/** Lets water fall down one side of the wheel: 1 for the south side, -1 for the north side. */
	private static void pourWater(GameTestHelper helper, int side) {
		BlockPos source = WHEEL.offset(0, 1, 2 * side);
		for (BlockPos wall : List.of(source.below(), source.east(), source.west(), source.offset(0, 0, side))) {
			helper.setBlock(wall, Blocks.STONE);
		}
		helper.setBlock(source, Blocks.WATER);
	}

	@GameTest(maxTicks = 200)
	public void waterWheelDrivesTwoMillstonesThroughAGearbox(GameTestHelper helper) {
		buildWheel(helper);
		BlockPos gearbox = WHEEL.east(2);
		helper.setBlock(WHEEL.east(), ModBlocks.SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
		helper.setBlock(gearbox, ModBlocks.GEARBOX);
		helper.setBlock(gearbox.above(), ModBlocks.MILLSTONE);
		helper.setBlock(gearbox.below(), ModBlocks.MILLSTONE);
		helper.runAtTickTime(25, () -> {
			assertSpeed(helper, gearbox.above(), 0);
			pourWater(helper, 1);
		});
		helper.runAtTickTime(90, () -> {
			assertSpeed(helper, WHEEL, WaterWheelBlockEntity.SPEED);
			assertSpeed(helper, gearbox.above(), WaterWheelBlockEntity.SPEED);
			assertSpeed(helper, gearbox.below(), WaterWheelBlockEntity.SPEED);
			helper.setBlock(WHEEL.offset(0, 1, -1), Blocks.STONE);
		});
		helper.runAtTickTime(110, () -> {
			assertSpeed(helper, WHEEL, 0);
			helper.setBlock(WHEEL.offset(0, 1, -1), Blocks.AIR);
		});
		helper.runAtTickTime(130, () -> {
			assertSpeed(helper, WHEEL, WaterWheelBlockEntity.SPEED);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void waterWheelFollowsTheWaterAndStillGrinds(GameTestHelper helper) {
		buildWheel(helper);
		BlockPos gearbox = WHEEL.east();
		helper.setBlock(gearbox, ModBlocks.GEARBOX);
		helper.setBlock(gearbox.above(), ModBlocks.MILLSTONE);
		ProcessingBlockEntity mill = helper.getBlockEntity(gearbox.above(), ProcessingBlockEntity.class);
		mill.setItem(INPUT, new ItemStack(Items.COAL));
		pourWater(helper, -1);
		helper.runAtTickTime(60, () -> assertSpeed(helper, WHEEL, -WaterWheelBlockEntity.SPEED));
		helper.runAtTickTime(270, () -> {
			helper.assertTrue(mill.getItem(OUTPUT).is(ModItems.COAL_DUST), "nothing was ground while turning backwards");
			helper.succeed();
		});
	}

	/** A crank on a large cog, which turns a small cog at its corner twice as fast, and that one a second small cog beside it. */
	@GameTest(maxTicks = 60)
	public void cogsTradeSpeedForLoad(GameTestHelper helper) {
		BlockPos large = new BlockPos(3, 2, 3);
		BlockPos small = large.offset(1, 0, 1);
		BlockPos second = small.east();
		helper.setBlock(large, ModBlocks.LARGE_COG);
		helper.setBlock(large.above(), ModBlocks.HAND_CRANK);
		helper.setBlock(small, ModBlocks.SMALL_COG);
		helper.setBlock(second, ModBlocks.SMALL_COG);
		keepTurning(helper, large.above(), 50);
		float crank = HandCrankBlockEntity.SPEED;
		helper.runAtTickTime(8, () -> {
			assertSpeed(helper, large, crank);
			assertSpeed(helper, small, -2 * crank);
			assertSpeed(helper, second, 2 * crank);
			// Twice as fast takes twice the power, which is more than one crank gives.
			helper.setBlock(second.above(), ModBlocks.MILLSTONE);
		});
		helper.runAtTickTime(12, () -> {
			helper.assertTrue(rotation(helper, second).isOverloaded(), "the fast millstone should be too much for a crank");
			helper.setBlock(second.above(), Blocks.AIR);
			helper.setBlock(large.below(), ModBlocks.MILLSTONE);
		});
		helper.runAtTickTime(18, () -> {
			assertSpeed(helper, large.below(), crank);
			// Three cogs in a triangle cannot turn: these two would have to go both ways.
			helper.setBlock(small.below(), ModBlocks.GEARBOX);
			helper.setBlock(second.below(), ModBlocks.GEARBOX);
		});
		helper.runAtTickTime(24, () -> {
			helper.assertTrue(rotation(helper, large).isJammed(), "cogs that work against each other should jam");
			assertSpeed(helper, large, 0);
			helper.destroyBlock(small.below());
		});
		helper.runAtTickTime(30, () -> {
			assertSpeed(helper, second, 2 * crank);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void clutchLetsGoWhenPowered(GameTestHelper helper) {
		helper.setBlock(MILL, ModBlocks.MILLSTONE);
		helper.setBlock(MILL.above(), ModBlocks.CLUTCH);
		helper.setBlock(MILL.above(2), ModBlocks.HAND_CRANK);
		keepTurning(helper, MILL.above(2), 50);
		helper.runAtTickTime(8, () -> {
			assertSpeed(helper, MILL, HandCrankBlockEntity.SPEED);
			helper.setBlock(MILL.above().east(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(14, () -> {
			assertSpeed(helper, MILL, 0);
			assertSpeed(helper, MILL.above(2), HandCrankBlockEntity.SPEED);
			helper.setBlock(MILL.above().east(), Blocks.AIR);
		});
		helper.runAtTickTime(20, () -> {
			assertSpeed(helper, MILL, HandCrankBlockEntity.SPEED);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 140)
	public void windmillNeedsSailsAndRoom(GameTestHelper helper) {
		BlockPos hub = new BlockPos(3, 3, 3);
		helper.setBlock(hub, ModBlocks.WINDMILL_HUB.defaultBlockState().setValue(WindmillHubBlock.AXIS, Direction.Axis.X));
		var sail = ModBlocks.WINDMILL_SAIL.defaultBlockState().setValue(WindmillSailBlock.AXIS, Direction.Axis.X);
		for (BlockPos pos : List.of(hub.above(), hub.below(), hub.north())) {
			helper.setBlock(pos, sail);
		}
		helper.runAtTickTime(25, () -> {
			assertSpeed(helper, hub, 0);
			helper.setBlock(hub.south(), sail);
			helper.setBlock(hub.south(2), sail);
		});
		helper.runAtTickTime(50, () -> {
			assertSpeed(helper, hub, WindmillHubBlockEntity.SPEED);
			helper.assertTrue(rotation(helper, hub).powerProvided() == 20, "5 sails should give 20 power");
			helper.assertBlockProperty(hub.south(2), WindmillSailBlock.ATTACHED, true);
			helper.setBlock(hub.offset(0, 1, 1), Blocks.STONE);
		});
		helper.runAtTickTime(75, () -> {
			assertSpeed(helper, hub, 0);
			helper.assertBlockProperty(hub.south(2), WindmillSailBlock.ATTACHED, false);
			helper.setBlock(hub.offset(0, 1, 1), Blocks.AIR);
		});
		helper.runAtTickTime(100, () -> {
			assertSpeed(helper, hub, WindmillHubBlockEntity.SPEED);
			helper.destroyBlock(hub);
		});
		helper.runAtTickTime(103, () -> {
			helper.assertBlockProperty(hub.above(), WindmillSailBlock.ATTACHED, false);
			helper.succeed();
		});
	}

	/** A source of 20 power that runs at once: a hub with 5 sails, and a gearbox behind it. Returns the gearbox's position. */
	private static BlockPos buildWindmill(GameTestHelper helper) {
		BlockPos hub = new BlockPos(0, 4, 3);
		helper.setBlock(hub, ModBlocks.WINDMILL_HUB.defaultBlockState().setValue(WindmillHubBlock.AXIS, Direction.Axis.X));
		var sail = ModBlocks.WINDMILL_SAIL.defaultBlockState().setValue(WindmillSailBlock.AXIS, Direction.Axis.X);
		for (BlockPos pos : List.of(hub.above(), hub.above(2), hub.below(), hub.north(), hub.south(), hub.south(2), hub.north(2), hub.below(2))) {
			helper.setBlock(pos, sail);
		}
		helper.setBlock(hub.east(), ModBlocks.GEARBOX);
		return hub.east();
	}

	@GameTest(maxTicks = 300)
	public void pressMakesPlatesFromOneIngot(GameTestHelper helper) {
		BlockPos pos = buildWindmill(helper).above();
		helper.setBlock(pos, ModBlocks.PRESS);
		ProcessingBlockEntity press = helper.getBlockEntity(pos, ProcessingBlockEntity.class);
		press.setItem(INPUT, new ItemStack(Items.GOLD_INGOT));
		helper.assertFalse(press.canPlaceItem(INPUT, new ItemStack(Items.DIRT)), "the press takes dirt");
		helper.succeedWhen(() -> {
			assertStack(helper, press.getItem(OUTPUT), ModItems.GOLD_PLATE, 1);
			helper.assertTrue(press.getItem(INPUT).isEmpty(), "input left over");
		});
	}

	@GameTest(maxTicks = 360)
	public void mixerNeedsEveryIngredient(GameTestHelper helper) {
		BlockPos pos = buildWindmill(helper).above();
		helper.setBlock(pos, ModBlocks.MIXER);
		ProcessingBlockEntity mixer = helper.getBlockEntity(pos, ProcessingBlockEntity.class);
		int output = 4;
		mixer.setItem(2, new ItemStack(ModItems.COPPER_DUST, 3));
		helper.assertFalse(mixer.canPlaceItem(0, new ItemStack(ModItems.COPPER_DUST)), "the same item should not fill a second slot");
		helper.assertTrue(mixer.canPlaceItem(0, new ItemStack(ModItems.TIN_DUST)), "tin dust should fit");
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(mixer.getItem(output).isEmpty() && mixer.getItem(2).getCount() == 3, "something was mixed without tin");
			mixer.setItem(0, new ItemStack(ModItems.TIN_DUST, 2));
		});
		helper.runAtTickTime(340, () -> {
			ItemStack blend = mixer.getItem(output);
			helper.assertTrue(blend.is(ModItems.BRONZE_BLEND) && blend.getCount() >= 4 && blend.getCount() <= 5, "got " + blend);
			helper.assertTrue(mixer.getItem(2).isEmpty() && mixer.getItem(0).getCount() == 1, "wrong amounts were used");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void sawCutsPlanksAndFellsOnlyRealTrees(GameTestHelper helper) {
		BlockPos gearbox = buildWindmill(helper);
		BlockPos pos = gearbox.east();
		helper.setBlock(pos, ModBlocks.SAW.defaultBlockState().setValue(SawBlock.FACING, Direction.EAST));
		ProcessingBlockEntity saw = helper.getBlockEntity(pos, ProcessingBlockEntity.class);
		saw.setItem(INPUT, new ItemStack(Items.BIRCH_LOG));
		BlockPos trunk = pos.east();
		helper.setBlock(trunk, Blocks.OAK_LOG);
		helper.setBlock(trunk.above(), Blocks.OAK_LOG);
		helper.setBlock(trunk.above(2), Blocks.OAK_LOG);
		helper.setBlock(trunk.above(3), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		helper.runAtTickTime(160, () -> {
			assertStack(helper, saw.getItem(OUTPUT), Items.BIRCH_PLANKS, 6);
			helper.assertBlockPresent(Blocks.AIR, trunk);
			helper.assertBlockPresent(Blocks.OAK_LOG, trunk.above());
			// Now it is a tree that grew by itself.
			helper.setBlock(trunk.above(3), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, 1));
			helper.setBlock(trunk, Blocks.OAK_LOG);
		});
		helper.runAtTickTime(290, () -> {
			for (int i = 0; i < 3; i++) {
				helper.assertBlockPresent(Blocks.AIR, trunk.above(i));
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void drillMinesWhatAnIronPickaxeCan(GameTestHelper helper) {
		BlockPos gearbox = buildWindmill(helper);
		BlockPos pos = gearbox.east();
		helper.setBlock(pos, ModBlocks.DRILL.defaultBlockState().setValue(DrillBlock.FACING, Direction.EAST));
		helper.setBlock(pos.east(), Blocks.IRON_ORE);
		helper.runAtTickTime(180, () -> {
			helper.assertItemEntityPresent(Items.RAW_IRON);
			helper.assertBlockPresent(Blocks.AIR, pos.east());
			helper.setBlock(pos.east(), Blocks.CHEST);
		});
		helper.runAtTickTime(290, () -> {
			helper.assertBlockPresent(Blocks.CHEST, pos.east());
			helper.succeed();
		});
	}

	/** Chest, hatch, a row of belts, hatch, chest. The belts are turned from the side of one of them. */
	@GameTest(maxTicks = 300)
	public void beltsAndHatchesCarryItemsBetweenChests(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			helper.setBlock(new BlockPos(x, 0, 2), Blocks.STONE);
		}
		BlockPos from = new BlockPos(0, 1, 2);
		BlockPos to = new BlockPos(6, 1, 2);
		helper.setBlock(from, Blocks.CHEST);
		helper.setBlock(from.east(), ModBlocks.HATCH.defaultBlockState().setValue(HatchBlock.FACING, Direction.EAST));
		for (int x = 2; x < 5; x++) {
			helper.setBlock(new BlockPos(x, 1, 2), ModBlocks.BELT.defaultBlockState().setValue(BeltBlock.FACING, Direction.EAST));
		}
		helper.setBlock(to.west(), ModBlocks.HATCH.defaultBlockState().setValue(HatchBlock.FACING, Direction.EAST));
		helper.setBlock(to, Blocks.CHEST);
		BlockPos crank = new BlockPos(3, 1, 3);
		helper.setBlock(crank, ModBlocks.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.SOUTH));
		((net.minecraft.world.Container)helper.getBlockEntity(from, net.minecraft.world.level.block.entity.ChestBlockEntity.class)).setItem(0, new ItemStack(Items.APPLE, 10));
		keepTurning(helper, crank, 290);
		helper.runAtTickTime(10, () -> {
			assertSpeed(helper, new BlockPos(2, 1, 2), HandCrankBlockEntity.SPEED);
			assertSpeed(helper, new BlockPos(4, 1, 2), HandCrankBlockEntity.SPEED);
		});
		helper.succeedWhen(() -> {
			int arrived = ((net.minecraft.world.Container)helper.getBlockEntity(to, net.minecraft.world.level.block.entity.ChestBlockEntity.class)).countItem(Items.APPLE);
			helper.assertTrue(arrived == 10, arrived + " of 10 apples arrived");
		});
	}

	@GameTest(maxTicks = 700)
	public void tapperCollectsSapOnlyFromSpruce(GameTestHelper helper) {
		BlockPos log = new BlockPos(3, 2, 3);
		var tapper = ModBlocks.TAPPER.defaultBlockState().setValue(TapperBlock.FACING, Direction.EAST);
		helper.setBlock(log, Blocks.OAK_LOG);
		helper.assertFalse(tapper.canSurvive(helper.getLevel(), helper.absolutePos(log.east())), "a tapper fits on oak");
		helper.setBlock(log, Blocks.SPRUCE_LOG);
		helper.setBlock(log.east(), tapper);
		helper.runAtTickTime(TapperBlockEntity.TICKS_PER_SAP + 5, () -> {
			assertStack(helper, helper.getBlockEntity(log.east(), TapperBlockEntity.class).getItem(0), ModItems.SAP, 1);
			helper.assertBlockProperty(log.east(), TapperBlock.FILLING, 1);
			helper.setBlock(log, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, log.east());
			helper.assertItemEntityPresent(ModItems.SAP);
			helper.succeed();
		});
	}

	/** Every recipe file of ours must have been read, and make one of our items or a vanilla one. */
	@GameTest
	public void everyItemExceptRawOnesHasARecipe(GameTestHelper helper) {
		var recipes = helper.getLevel().recipeAccess().getRecipes();
		var registries = helper.getLevel().registryAccess();
		for (Item item : ModItems.all()) {
			if (List.of(ModItems.TIN_ORE, ModItems.DEEPSLATE_TIN_ORE, ModItems.RAW_TIN, ModItems.SAP).contains(item)) {
				continue;
			}
			boolean found = recipes.stream().anyMatch(holder -> {
				if (holder.value() instanceof MachineRecipe recipe) {
					return recipe.result().create().is(item);
				}
				if (holder.value() instanceof CastingRecipe recipe) {
					return recipe.result().create().is(item);
				}
				var context = SlotDisplayContext.fromLevel(helper.getLevel());
				return holder.value().display().stream().anyMatch(display -> display.result().resolveForStacks(context).stream().anyMatch(stack -> stack.is(item)));
			});
			helper.assertTrue(found, "there is no way to make " + item);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 300)
	public void hoppersFeedAndEmptyTheMillstone(GameTestHelper helper) {
		BlockPos crank = buildMill(helper);
		BlockPos feeder = MILL.east();
		BlockPos drain = MILL.below();
		helper.setBlock(feeder, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		helper.setBlock(drain, Blocks.HOPPER);
		net.minecraft.world.Container hopper = (net.minecraft.world.Container)helper.getBlockEntity(feeder, net.minecraft.world.level.block.entity.HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.DIAMOND));
		hopper.setItem(1, new ItemStack(Items.COAL));
		keepTurning(helper, crank, 200);
		helper.succeedWhen(() -> {
			helper.assertContainerContains(drain, ModItems.COAL_DUST);
			helper.assertContainerContains(feeder, Items.DIAMOND);
		});
	}

	@GameTest
	public void everyBlockDropsSomethingAndBreakingSpillsContents(GameTestHelper helper) {
		buildMill(helper);
		millstone(helper).setItem(INPUT, new ItemStack(Items.RAW_COPPER, 5));
		helper.destroyBlock(MILL);
		helper.assertItemEntityPresent(Items.RAW_COPPER);
		for (net.minecraft.world.level.block.Block block : List.of(
			ModBlocks.TIMBER_FRAME, ModBlocks.SHAFT, ModBlocks.HAND_CRANK, ModBlocks.WATER_WHEEL, ModBlocks.GEARBOX, ModBlocks.MILLSTONE, ModBlocks.SMALL_COG, ModBlocks.LARGE_COG,
			ModBlocks.PRESS, ModBlocks.MIXER, ModBlocks.SAW, ModBlocks.DRILL, ModBlocks.BELT, ModBlocks.HATCH, ModBlocks.TAPPER, ModBlocks.CLUTCH, ModBlocks.WINDMILL_HUB, ModBlocks.WINDMILL_SAIL, ModBlocks.TIN_ORE, ModBlocks.DEEPSLATE_TIN_ORE,
			ModBlocks.STEEL_FRAME, ModBlocks.FIREBOX, ModBlocks.BOILER_CASING, ModBlocks.FLUID_PIPE, ModBlocks.VALVE, ModBlocks.PUMP, ModBlocks.TANK, ModBlocks.CRUCIBLE,
			ModBlocks.CASTING_TABLE, ModBlocks.STEAM_ENGINE, ModBlocks.STEAM_HAMMER
		)) {
			List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(
				block.defaultBlockState(), helper.getLevel(), helper.absolutePos(MILL), null, null, new ItemStack(Items.STONE_PICKAXE)
			);
			helper.assertTrue(drops.size() == 1 && !drops.getFirst().isEmpty(), block + " drops " + drops);
		}
		helper.assertTrue(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ModBlocks.TIN_ORE.defaultBlockState()), "stone pickaxe should mine tin");
		helper.assertFalse(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(ModBlocks.TIN_ORE.defaultBlockState()), "wooden pickaxe should not mine tin");
		helper.succeed();
	}

	private static ItemStack craft(GameTestHelper helper, int width, int height, Item... grid) {
		List<ItemStack> stacks = java.util.Arrays.stream(grid).map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList();
		CraftingInput input = CraftingInput.of(width, height, stacks);
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "got " + stack + ", expected " + count + " " + item);
	}

	/** Walks the whole way from raw ore to the millstone, so that no step can be missing. */
	@GameTest
	public void everythingUpToTheMillstoneCanBeCrafted(GameTestHelper helper) {
		Item copper = Items.RAW_COPPER;
		Item bronze = ModItems.BRONZE_INGOT;
		Item plank = Items.OAK_PLANKS;
		Item log = Items.STRIPPED_SPRUCE_LOG;
		assertStack(helper, craft(helper, 2, 2, copper, copper, copper, ModItems.RAW_TIN), ModItems.BRONZE_BLEND, 4);
		SingleRecipeInput blend = new SingleRecipeInput(new ItemStack(ModItems.BRONZE_BLEND));
		assertStack(
			helper,
			helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, blend, helper.getLevel()).orElseThrow().value().assemble(blend),
			bronze,
			1
		);
		assertStack(helper, craft(helper, 3, 3, null, bronze, null, bronze, Items.IRON_NUGGET, bronze, null, bronze, null), ModItems.BRONZE_GEAR, 1);
		assertStack(helper, craft(helper, 1, 2, bronze, bronze), ModItems.SHAFT, 4);
		assertStack(helper, craft(helper, 3, 3, log, plank, log, plank, ModItems.BRONZE_GEAR, plank, log, plank, log), ModItems.TIMBER_FRAME, 1);
		Item shaft = ModItems.SHAFT;
		assertStack(helper, craft(helper, 3, 3, plank, plank, plank, plank, shaft, plank, plank, plank, plank), ModItems.WATER_WHEEL, 1);
		assertStack(helper, craft(helper, 3, 3, null, shaft, null, shaft, ModItems.TIMBER_FRAME, shaft, null, shaft, null), ModItems.GEARBOX, 1);
		assertStack(helper, craft(helper, 3, 2, Items.STICK, plank, Items.STICK, null, ModItems.SHAFT, null), ModItems.HAND_CRANK, 1);
		assertStack(
			helper, craft(helper, 3, 2, Items.SMOOTH_STONE_SLAB, ModItems.SHAFT, Items.SMOOTH_STONE_SLAB, null, ModItems.TIMBER_FRAME, null), ModItems.MILLSTONE, 1
		);
		assertStack(
			helper,
			craft(helper, 3, 3, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, null, Items.STICK, null, null, Items.STICK, null),
			ModItems.FORGE_HAMMER,
			1
		);
		assertStack(helper, craft(helper, 3, 1, bronze, bronze, ModItems.FORGE_HAMMER), ModItems.BRONZE_PLATE, 1);
		helper.succeed();
	}

	@GameTest
	public void forgeHammerWearsDownAndBreaks(GameTestHelper helper) {
		ItemStack hammer = new ItemStack(ModItems.FORGE_HAMMER);
		int uses = 0;
		while (!hammer.isEmpty()) {
			net.minecraft.world.item.ItemStackTemplate left = hammer.getCraftingRemainder();
			hammer = left == null ? ItemStack.EMPTY : left.create();
			uses++;
		}
		helper.assertTrue(uses == 128, "hammer lasted " + uses + " uses");
		helper.succeed();
	}

	@GameTest
	public void tinOreGeneratesInTheOverworld(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		var features = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value().getGenerationSettings().features();
		boolean found = features.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal())
			.stream()
			.anyMatch(feature -> feature.unwrapKey().map(key -> key.identifier().toString().equals("bigfatmod:ore_tin")).orElse(false));
		helper.assertTrue(found, "plains has no tin ore");
		helper.succeed();
	}
}
