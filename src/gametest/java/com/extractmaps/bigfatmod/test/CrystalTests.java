package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crystal.SeedBlock;
import com.extractmaps.bigfatmod.gen.MeteoriteFeature;
import com.extractmaps.bigfatmod.gen.SpreadPlacement;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.DeviceStatus;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Crystals, what they react with, and the machines that make chips and dense matter. */
public class CrystalTests {
	private static final BlockPos POS = new BlockPos(3, 2, 3);

	private static DeviceBlockEntity powered(GameTestHelper helper, Block machine, ItemStack... items) {
		helper.setBlock(POS, machine);
		helper.setBlock(POS.below(), ModBlocks.CREATIVE_BATTERY);
		DeviceBlockEntity device = helper.getBlockEntity(POS, DeviceBlockEntity.class);
		for (int i = 0; i < items.length; i++) {
			device.setItem(i, items[i]);
		}

		return device;
	}

	private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "got " + stack + ", expected " + count + " " + item);
	}

	private static List<ItemStack> mine(GameTestHelper helper, BlockPos pos) {
		return Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, new ItemStack(Items.IRON_PICKAXE));
	}

	private static void drop(GameTestHelper helper, Item item, BlockPos pos) {
		helper.spawnItem(item, pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F);
	}

	@GameTest
	public void crystalsGrowInFourStepsAndOnlyOnTheirOwnSide(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.FINE_SEED_BLOCK);
		helper.setBlock(POS.north(), Blocks.STONE);
		BlockPos seed = helper.absolutePos(POS);
		helper.assertFalse(SeedBlock.grow(helper.getLevel(), seed, Direction.NORTH), "a crystal grew into stone");
		SeedBlock.grow(helper.getLevel(), seed, Direction.UP);
		helper.assertBlockPresent(ModBlocks.SMALL_NOVIUM_BUD, POS.above());
		assertStack(helper, mine(helper, POS.above()).getFirst(), ModItems.NOVIUM_DUST, 1);
		for (int i = 0; i < 3; i++) {
			helper.assertTrue(SeedBlock.grow(helper.getLevel(), seed, Direction.UP), "it stopped growing");
		}

		helper.assertBlockPresent(ModBlocks.NOVIUM_CLUSTER, POS.above());
		helper.assertFalse(SeedBlock.grow(helper.getLevel(), seed, Direction.UP), "it grew past full size");
		assertStack(helper, mine(helper, POS.above()).getFirst(), ModItems.NOVIUM_CRYSTAL, 4);
		helper.assertBlockProperty(POS.above(), AmethystClusterBlock.FACING, Direction.UP);
		helper.setBlock(POS, ModBlocks.PERFECT_SEED_BLOCK);
		assertStack(helper, mine(helper, POS).getFirst(), ModItems.FINE_SEED_BLOCK, 1);
		helper.succeed();
	}

	@GameTest
	public void seedBlocksWearOutButPerfectOnesDoNot(GameTestHelper helper) {
		helper.setBlock(POS, ModBlocks.FINE_SEED_BLOCK);
		BlockPos perfect = POS.east(3);
		helper.setBlock(perfect, ModBlocks.PERFECT_SEED_BLOCK);
		for (int i = 0; i < 4000; i++) {
			for (BlockPos pos : List.of(POS, perfect)) {
				helper.getBlockState(pos).randomTick(helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getRandom());
				for (Direction side : Direction.values()) {
					if (helper.getBlockState(pos.relative(side)).is(ModBlocks.NOVIUM_CLUSTER)) {
						helper.setBlock(pos.relative(side), Blocks.AIR);
					}
				}
			}
		}

		helper.assertBlockPresent(ModBlocks.SPENT_SEED_BLOCK, POS);
		helper.assertBlockPresent(ModBlocks.PERFECT_SEED_BLOCK, perfect);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void chargedCrystalsReactInWaterButNotOnLand(GameTestHelper helper) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(POS.relative(side), Blocks.STONE);
		}

		helper.setBlock(POS.below(), Blocks.STONE);
		BlockPos land = POS.east(3).south(2);
		helper.setBlock(land.below(), Blocks.STONE);
		helper.setBlock(POS, Blocks.WATER);
		for (BlockPos pos : List.of(POS, land)) {
			drop(helper, ModItems.CHARGED_CRYSTAL, pos);
			drop(helper, Items.REDSTONE, pos);
			drop(helper, Items.AMETHYST_SHARD, pos);
		}

		helper.runAtTickTime(80, () -> {
			helper.assertItemEntityCountIs(ModItems.NEXITE_CRYSTAL, POS, 1.0, 2);
			helper.assertItemEntityNotPresent(ModItems.CHARGED_CRYSTAL, POS, 1.0);
			helper.assertItemEntityPresent(ModItems.CHARGED_CRYSTAL, land, 1.0);
			drop(helper, ModItems.CHARGED_CRYSTAL, POS);
			drop(helper, ModItems.SPENT_SEED_BLOCK, POS);
		});
		helper.runAtTickTime(160, () -> {
			helper.assertItemEntityPresent(ModItems.WORN_SEED_BLOCK, POS, 1.0);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 500)
	public void etcherKeepsItsTemplateAndMakesAChip(GameTestHelper helper) {
		DeviceBlockEntity etcher = powered(helper, ModBlocks.ETCHER, new ItemStack(ModItems.SIGNAL_TEMPLATE), new ItemStack(ModItems.GOLD_PLATE, 2));
		helper.runAtTickTime(230, () -> {
			assertStack(helper, etcher.getItem(3), ModItems.SIGNAL_CIRCUIT, 2);
			assertStack(helper, etcher.getItem(0), ModItems.SIGNAL_TEMPLATE, 1);
			helper.assertTrue(etcher.getItem(1).isEmpty(), "the gold was not used up");
			ItemStack circuits = etcher.removeItem(3, 2);
			etcher.setItem(0, new ItemStack(ModItems.SILICON_WAFER, 2));
			etcher.setItem(1, new ItemStack(Items.REDSTONE, 2));
			etcher.setItem(2, circuits);
		});
		helper.runAtTickTime(460, () -> {
			assertStack(helper, etcher.getItem(3), ModItems.SIGNAL_CHIP, 2);
			helper.assertTrue(etcher.getItem(0).isEmpty() && etcher.getItem(1).isEmpty() && etcher.getItem(2).isEmpty(), "something was left over");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void etcherMakesTheTemplateThatWasPicked(GameTestHelper helper) {
		Item circuit = helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM).getOrThrow(ResourceKey.create(Registries.ITEM, BigFatMod.id("strange_circuit"))).value();
		DeviceBlockEntity etcher = powered(helper, ModBlocks.ETCHER, new ItemStack(circuit), new ItemStack(ModItems.STEEL_BLOCK));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		DeviceMenu menu = (DeviceMenu)etcher.createMenu(1, player.getInventory(), player);
		helper.assertTrue(menu.recipes().size() == 4, "there are " + menu.recipes().size() + " choices");
		// In the order of their names: memory, quantum, signal, wafer.
		menu.clickMenuButton(player, DeviceMenu.BUTTON_CHOICE);
		menu.clickMenuButton(player, DeviceMenu.BUTTON_CHOICE);
		helper.runAtTickTime(240, () -> {
			assertStack(helper, etcher.getItem(3), ModItems.SIGNAL_TEMPLATE, 1);
			helper.assertTrue(etcher.getItem(0).isEmpty() && etcher.getItem(1).isEmpty(), "the circuit and the steel were not used up");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 900)
	public void chargerLinksSingularitiesInPairs(GameTestHelper helper) {
		DeviceBlockEntity charger = powered(helper, ModBlocks.CHARGER, new ItemStack(ModItems.SINGULARITY, 4), new ItemStack(ModItems.NEXITE_PEARL, 2));
		long[] first = new long[1];
		helper.runAtTickTime(430, () -> {
			assertStack(helper, charger.getItem(2), ModItems.LINKED_SINGULARITY, 2);
			first[0] = charger.getItem(2).get(ModComponents.LINK);
			helper.assertTrue(charger.deviceStatus() == DeviceStatus.OUTPUT_FULL, "a second pair was mixed with the first");
			charger.removeItem(2, 2);
		});
		helper.runAtTickTime(870, () -> {
			assertStack(helper, charger.getItem(2), ModItems.LINKED_SINGULARITY, 2);
			helper.assertTrue(charger.getItem(2).get(ModComponents.LINK) != first[0], "two pairs share a link");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void compactorMakesDenseMatterAndThenSingularities(GameTestHelper helper) {
		DeviceBlockEntity compactor = powered(helper, ModBlocks.MATTER_COMPACTOR);
		for (int i = 0; i < 4; i++) {
			helper.runAtTickTime(5 + i * 25, () -> {
				helper.assertTrue(compactor.getItem(0).isEmpty(), "it is too slow");
				compactor.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
			});
		}

		helper.runAtTickTime(130, () -> {
			assertStack(helper, compactor.getItem(1), ModItems.DENSE_MATTER, 1);
			compactor.setItem(1, ItemStack.EMPTY);
			compactor.setItem(0, new ItemStack(ModItems.DENSE_MATTER, 64));
		});
		helper.runAtTickTime(170, () -> {
			assertStack(helper, compactor.getItem(1), ModItems.SINGULARITY, 1);
			helper.assertFalse(compactor.canPlaceItem(0, new ItemStack(ModItems.SINGULARITY)), "it would throw singularities away");
			helper.succeed();
		});
	}

	@GameTest
	public void meteoritesAndWrecksComeFromOnlyOneMod(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		boolean ours = access.lookupOrThrow(Registries.BIOME)
			.getOrThrow(Biomes.PLAINS)
			.value()
			.getGenerationSettings()
			.features()
			.get(GenerationStep.Decoration.LOCAL_MODIFICATIONS.ordinal())
			.stream()
			.anyMatch(feature -> feature.unwrapKey().map(key -> key.identifier().equals(BigFatMod.id("fallen_meteorite"))).orElse(false));
		helper.assertTrue(ours != BigFatMod.HAS_WORLD_MOD, "our meteorites: " + ours);
		boolean wrecks = access.lookupOrThrow(Registries.STRUCTURE_SET).get(ResourceKey.create(Registries.STRUCTURE_SET, BigFatMod.id("spacecraft"))).isPresent();
		helper.assertTrue(wrecks != BigFatMod.HAS_WORLD_MOD, "our wrecks: " + wrecks);
		if (BigFatMod.HAS_WORLD_MOD) {
			var theirs = access.lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, BigFatMod.id("meteorite"))).value();
			helper.assertTrue(theirs instanceof MeteoriteFeature, "the meteorites of the world mod have no seed blocks");
		}

		helper.succeed();
	}

	@GameTest
	public void meteoritesAreFarApart(GameTestHelper helper) {
		var level = helper.getLevel();
		var placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, BigFatMod.id("fallen_meteorite"))).value();
		SpreadPlacement spread = (SpreadPlacement)placed.placement().getFirst();
		java.util.List<ChunkPos> all = new java.util.ArrayList<>();
		for (int x = -8; x < 8; x++) {
			for (int z = -8; z < 8; z++) {
				ChunkPos chunk = spread.chosenChunk(level, x, z);
				helper.assertTrue(chunk != null && chunk.equals(spread.chosenChunk(level, x, z)), "one square disagrees with itself");
				for (ChunkPos other : all) {
					double away = Math.hypot(chunk.x() - other.x(), chunk.z() - other.z()) * 16 - 16;
					helper.assertTrue(away >= 1000, "two meteorites are " + away + " blocks apart");
				}
				all.add(chunk);
			}
		}
		helper.succeed();
	}
}
