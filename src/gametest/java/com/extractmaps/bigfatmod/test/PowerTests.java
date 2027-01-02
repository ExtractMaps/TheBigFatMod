package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.DeviceStatus;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** Generators, batteries and the machines that they power. */
public class PowerTests {
	private static final BlockPos POS = new BlockPos(3, 2, 3);

	private static DeviceBlockEntity device(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, DeviceBlockEntity.class);
	}

	private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "got " + stack + ", expected " + count + " " + item);
	}

	private static void press(GameTestHelper helper, BlockPos pos, int button) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		device(helper, pos).createMenu(1, player.getInventory(), player).clickMenuButton(player, button);
	}

	/** A machine with full power next to it. */
	private static DeviceBlockEntity powered(GameTestHelper helper, Block machine, ItemStack... items) {
		helper.setBlock(POS, machine);
		helper.setBlock(POS.below(), ModBlocks.CREATIVE_BATTERY);
		for (int i = 0; i < items.length; i++) {
			device(helper, POS).setItem(i, items[i]);
		}

		return device(helper, POS);
	}

	@GameTest(maxTicks = 300)
	public void generatorPowersWhatItTouchesAndWhatIsBehindAFrame(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.FUEL_GENERATOR);
		device(helper, POS).setItem(0, new ItemStack(Items.COAL, 2));
		BlockPos crusher = POS.east();
		helper.setBlock(crusher, ModBlocks.CRUSHER);
		device(helper, crusher).setItem(0, new ItemStack(Items.RAW_IRON, 2));
		helper.setBlock(POS.west(), ModBlocks.BASIC_FRAME);
		BlockPos behind = POS.west(2);
		helper.setBlock(behind, ModBlocks.PLATE_PRESS);
		BlockPos apart = POS.west(2).above(2);
		helper.setBlock(apart, ModBlocks.PLATE_PRESS);
		helper.runAtTickTime(250, () -> {
			assertStack(helper, device(helper, crusher).getItem(1), ModItems.IRON_DUST, 4);
			helper.assertTrue(device(helper, behind).stored() > 0, "no power went through the frame");
			helper.assertTrue(device(helper, apart).stored() == 0, "power jumped through the air");
			helper.assertTrue(device(helper, POS).getItem(0).getCount() == 1, "the generator used a strange amount of coal");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void generatorWaitsWhileItIsFull(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.FUEL_GENERATOR);
		device(helper, POS).setItem(0, new ItemStack(Items.STICK, 64));
		helper.runAtTickTime(560, () -> {
			helper.assertTrue(device(helper, POS).deviceStatus() == DeviceStatus.POWER_FULL, "status is " + device(helper, POS).deviceStatus());
			int left = device(helper, POS).getItem(0).getCount();
			helper.runAfterDelay(100, () -> {
				helper.assertTrue(device(helper, POS).getItem(0).getCount() == left, "fuel burned for nothing");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 200)
	public void stackedBatteriesFillFromTheBottomAndKeepPowerWhenMined(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.SMALL_BATTERY);
		helper.setBlock(POS.above(), ModBlocks.SMALL_BATTERY);
		DeviceBlockEntity top = device(helper, POS.above());
		for (int i = 0; i < 20; i++) {
			helper.runAtTickTime(2 + i, () -> top.insert(400));
		}

		helper.runAtTickTime(40, () -> {
			helper.assertTrue(top.stored() == 0 && device(helper, POS).stored() == 8000, "the bottom one holds " + device(helper, POS).stored());
			List<ItemStack> drops = Block.getDrops(helper.getBlockState(POS), helper.getLevel(), helper.absolutePos(POS), device(helper, POS), null, new ItemStack(Items.STONE_PICKAXE));
			helper.assertTrue(drops.size() == 1 && Long.valueOf(8000).equals(drops.getFirst().get(ModComponents.POWER)), "dropped " + drops);

			BlockPos other = POS.east(2);
			helper.setBlock(other, ModBlocks.SMALL_BATTERY);
			device(helper, other).applyComponentsFromItemStack(drops.getFirst());
			helper.assertTrue(device(helper, other).stored() == 8000, "the placed one holds " + device(helper, other).stored());
			helper.setBlock(other.east(), ModBlocks.CRUSHER);
		});
		helper.runAtTickTime(80, () -> {
			helper.assertTrue(device(helper, POS.east(3)).stored() == Device.CRUSHER.capacity(), "the battery does not power the crusher");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void powerPassesThroughBatteriesAndMachinesComeFirst(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.FUEL_GENERATOR);
		device(helper, POS).setItem(0, new ItemStack(Items.COAL));
		helper.setBlock(POS.east(), ModBlocks.LARGE_BATTERY);
		helper.setBlock(POS.east(2), ModBlocks.CRUSHER);
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(device(helper, POS.east(2)).stored() > 2000, "the crusher only has " + device(helper, POS.east(2)).stored());
			helper.assertTrue(device(helper, POS.east()).stored() == 0, "the battery took power before the crusher was full");
		});
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(device(helper, POS.east()).stored() > 0, "the battery does not charge");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void smelterTakesItsTwoItemsInAnyOrderAndStopsWhenFull(GameTestHelper helper) {
		DeviceBlockEntity smelter = powered(helper, ModBlocks.ALLOY_SMELTER, new ItemStack(ModItems.COAL_DUST, 5), new ItemStack(Items.IRON_INGOT, 9));
		helper.assertFalse(smelter.canPlaceItem(1, new ItemStack(ModItems.COAL_DUST)), "coal dust would fill both slots");
		smelter.setItem(2, new ItemStack(ModItems.STEEL_INGOT, 63));
		helper.runAtTickTime(290, () -> {
			assertStack(helper, smelter.getItem(2), ModItems.STEEL_INGOT, 64);
			assertStack(helper, smelter.getItem(0), ModItems.COAL_DUST, 3);
			assertStack(helper, smelter.getItem(1), Items.IRON_INGOT, 8);
			helper.assertTrue(smelter.deviceStatus() == DeviceStatus.OUTPUT_FULL, "status is " + smelter.deviceStatus());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void smelterMakesBronze(GameTestHelper helper) {
		DeviceBlockEntity smelter = powered(helper, ModBlocks.ALLOY_SMELTER, new ItemStack(Items.COPPER_INGOT, 3), new ItemStack(ModItems.TIN_INGOT, 1));
		helper.succeedWhen(() -> assertStack(helper, smelter.getItem(2), ModItems.BRONZE_INGOT, 4));
	}

	@GameTest(maxTicks = 200)
	public void electricFurnaceSmeltsFourThingsAtOnce(GameTestHelper helper) {
		DeviceBlockEntity furnace = powered(
			helper, ModBlocks.ELECTRIC_FURNACE, new ItemStack(ModItems.IRON_DUST), new ItemStack(Items.SAND), new ItemStack(Items.BEEF), new ItemStack(ModItems.SAP)
		);
		helper.assertFalse(furnace.canPlaceItem(0, new ItemStack(Items.DIAMOND)), "a diamond does not smelt");
		helper.runAtTickTime(115, () -> {
			assertStack(helper, furnace.getItem(4), Items.IRON_INGOT, 1);
			assertStack(helper, furnace.getItem(5), Items.GLASS, 1);
			assertStack(helper, furnace.getItem(6), Items.COOKED_BEEF, 1);
			assertStack(helper, furnace.getItem(7), ModItems.RUBBER, 1);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void redstoneModesAndEjectButtonWork(GameTestHelper helper) {
		DeviceBlockEntity press = powered(helper, ModBlocks.PLATE_PRESS, new ItemStack(Items.IRON_INGOT, 2));
		helper.setBlock(POS.east(), Blocks.CHEST);
		press(helper, POS, DeviceMenu.BUTTON_MODE);
		press(helper, POS, DeviceMenu.BUTTON_EJECT);
		helper.runAtTickTime(20, () -> {
			helper.assertTrue(press.deviceStatus() == DeviceStatus.OFF, "it should wait for a signal");
			helper.setBlock(POS.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(press.deviceStatus() == DeviceStatus.WORKING, "it should work with a signal");
			press(helper, POS, DeviceMenu.BUTTON_MODE);
		});
		helper.runAtTickTime(50, () -> {
			helper.assertTrue(press.deviceStatus() == DeviceStatus.OFF, "a signal should stop it now");
			helper.setBlock(POS.above(), Blocks.AIR);
		});
		helper.succeedWhen(() -> helper.assertContainerContains(POS.east(), ModItems.IRON_PLATE));
	}

	@GameTest(maxTicks = 300)
	public void hoppersFeedAndEmptyTheCrusher(GameTestHelper helper) {
		BlockPos crusher = POS.above();
		helper.setBlock(crusher, ModBlocks.CRUSHER);
		helper.setBlock(crusher.west(), ModBlocks.CREATIVE_BATTERY);
		helper.setBlock(crusher.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		helper.setBlock(crusher.below(), Blocks.HOPPER);
		Container feeder = helper.getBlockEntity(crusher.east(), HopperBlockEntity.class);
		feeder.setItem(0, new ItemStack(Items.DIAMOND));
		feeder.setItem(1, new ItemStack(Items.COAL));
		helper.succeedWhen(() -> {
			helper.assertContainerContains(crusher.below(), ModItems.COAL_DUST);
			helper.assertContainerContains(crusher.east(), Items.DIAMOND);
		});
	}

	/** A hopper that feeds the machine must not get its finished items, or they block the line. */
	@GameTest(maxTicks = 400)
	public void ejectButtonLeavesTheFeedingHopperAlone(GameTestHelper helper) {
		powered(helper, ModBlocks.CRUSHER, ItemStack.EMPTY);
		helper.setBlock(POS.above(), Blocks.HOPPER);
		helper.getBlockEntity(POS.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 2));
		helper.setBlock(POS.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		press(helper, POS, DeviceMenu.BUTTON_EJECT);
		helper.onEachTick(() -> helper.assertTrue(
			helper.getBlockEntity(POS.above(), HopperBlockEntity.class).countItem(ModItems.COAL_DUST) == 0, "the dust went back into the hopper that feeds the crusher"
		));
		helper.runAtTickTime(300, () -> {
			helper.assertTrue(helper.getBlockEntity(POS.east(), HopperBlockEntity.class).countItem(ModItems.COAL_DUST) == 2, "a hopper that leads away should get the dust");
			helper.succeed();
		});
	}

	@GameTest
	public void screensHaveTheRightSlotsAndShiftClickFindsThem(GameTestHelper helper) {
		for (Device device : Device.values()) {
			helper.setBlock(POS, device.block());
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			var menu = device(helper, POS).createMenu(1, player.getInventory(), player);
			helper.assertTrue(menu.slots.size() == device.slots() + 36 + ((DeviceMenu)menu).cardSlots(), device + " has " + menu.slots.size() + " slots");
			if (device.inputs() > 0) {
				Item item = switch (device) {
					case ELECTRIC_FURNACE -> Items.SAND;
					case PLATE_PRESS, ALLOY_SMELTER -> Items.IRON_INGOT;
					case CHARGER, ETCHER -> ModItems.NOVIUM_CRYSTAL;
					default -> Items.COAL;
				};
				player.getInventory().setItem(0, new ItemStack(item, 7));
				menu.quickMoveStack(player, device.slots() + 27);
				assertStack(helper, device(helper, POS).getItem(0), item, 7);
				menu.quickMoveStack(player, 0);
				helper.assertTrue(device(helper, POS).isEmpty() && player.getInventory().countItem(item) == 7, device + " did not give the items back");
			}
		}

		helper.succeed();
	}

	@GameTest
	public void numbersAreShortAndNeverRoundedUp(GameTestHelper helper) {
		long[] amounts = {0, 950, 1000, 1240, 42_000, 99_999, 100_000, 1_999_999, 2_000_000};
		String[] texts = {"0", "950", "1k", "1.24k", "42k", "99.9k", "100k", "1.99M", "2M"};
		for (int i = 0; i < amounts.length; i++) {
			helper.assertTrue(Power.shortNumber(amounts[i]).equals(texts[i]), amounts[i] + " became " + Power.shortNumber(amounts[i]));
		}

		helper.succeed();
	}

	/** Starts with what the world gives and makes everything that can be made, again and again. Items that need themselves would never turn up. */
	@GameTest
	public void everyItemCanBeReachedFromNothing(GameTestHelper helper) {
		Set<Item> found = new HashSet<>();
		BuiltInRegistries.ITEM.stream().filter(item -> !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("bigfatmod")).forEach(found::add);
		// What the world gives.
		found.addAll(Set.of(ModItems.TIN_ORE, ModItems.DEEPSLATE_TIN_ORE, ModItems.RAW_TIN, ModItems.SAP, ModItems.CREATIVE_BATTERY));
		for (String name : "raw_novium novium_ore meteor_rock scorched_hull hull_light ash strange_circuit perfect_seed_block fine_seed_block worn_seed_block spent_seed_block novium_crystal".split(" ")) {
			found.add(BuiltInRegistries.ITEM.getValue(BigFatMod.id(name)));
		}

		var context = SlotDisplayContext.fromLevel(helper.getLevel());
		boolean more = true;
		while (more) {
			more = false;
			if (found.contains(ModItems.MATTER_COMPACTOR)) {
				found.addAll(Set.of(ModItems.DENSE_MATTER, ModItems.SINGULARITY));
			}

			// Its recipe takes any full block, so it can't be looked up.
			if (found.contains(ModItems.CABLE_ANCHOR)) {
				found.add(ModItems.COVER_PANEL);
				// Comes out of the engraver.
				found.add(ModItems.NAME_PLATE);
			}

			for (RecipeHolder<?> holder : helper.getLevel().recipeAccess().getRecipes()) {
				List<Ingredient> needs;
				List<ItemStack> makes;
				if (holder.value() instanceof MachineRecipe recipe) {
					boolean machine = recipe.getType() == ModRecipes.WATER_MIXING.type || java.util.Arrays.stream(Device.values())
						.anyMatch(device -> device.recipes() != null && device.recipes().type == recipe.getType() && found.contains(device.block().asItem()));
					if (!machine) {
						continue;
					}

					needs = recipe.ingredients().stream().map(counted -> counted.ingredient()).toList();
					makes = List.of(recipe.result().create());
				} else {
					needs = holder.value().placementInfo().ingredients();
					makes = holder.value().display().stream().flatMap(display -> display.result().resolveForStacks(context).stream()).toList();
				}

				if (needs.stream().allMatch(need -> found.stream().anyMatch(item -> need.test(new ItemStack(item))))) {
					for (ItemStack stack : makes) {
						more |= found.add(stack.getItem());
					}
				}
			}
		}

		List<Item> missing = ModItems.all().stream().filter(item -> !found.contains(item)).toList();
		helper.assertTrue(missing.isEmpty(), "there is no way to make " + missing);
		helper.succeed();
	}

	@GameTest
	public void everyBlockDropsItselfAndBreakingSpillsContents(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.CRUSHER);
		device(helper, POS).setItem(0, new ItemStack(Items.RAW_COPPER, 5));
		helper.destroyBlock(POS);
		helper.assertItemEntityPresent(Items.RAW_COPPER);
		for (Item item : ModItems.all()) {
			Block block = Block.byItem(item);
			if (block == Blocks.AIR) {
				continue;
			}

			List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(POS), null, null, new ItemStack(Items.IRON_PICKAXE));
			helper.assertTrue(drops.size() == 1 && !drops.getFirst().isEmpty(), block + " drops " + drops);
			helper.assertTrue(block == ModBlocks.NOVIUM_ORE || !block.defaultBlockState().requiresCorrectToolForDrops() || new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(block.defaultBlockState()), "a stone pickaxe should mine " + block);
		}

		helper.assertFalse(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(ModBlocks.TIN_ORE.defaultBlockState()), "wooden pickaxe should not mine tin");
		helper.succeed();
	}
}
