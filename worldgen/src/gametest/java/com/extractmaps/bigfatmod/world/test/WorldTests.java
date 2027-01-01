package com.extractmaps.bigfatmod.world.test;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.extractmaps.bigfatmod.world.StoneSet;
import com.extractmaps.bigfatmod.world.WoodSet;
import com.extractmaps.bigfatmod.world.WorldBlocks;
import com.extractmaps.bigfatmod.world.WorldItems;
import com.extractmaps.bigfatmod.world.block.CranberryBlock;
import com.extractmaps.bigfatmod.world.block.FruitLeavesBlock;
import com.extractmaps.bigfatmod.world.gen.OverworldLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.loot.LootTable;

public class WorldTests {
	private static final BlockPos MIDDLE = new BlockPos(4, 1, 4);

	@GameTest
	public void everyBiomeAppearsAndIsReachable(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var source = MultiNoiseBiomeSource.createFromPreset(
			registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD)
		);
		for (ResourceKey<Biome> biome : OverworldLayout.ALL) {
			helper.assertTrue(registries.lookupOrThrow(Registries.BIOME).getOrThrow(biome).is(BiomeTags.IS_OVERWORLD), biome + " is not tagged as an Overworld biome");
		}

		Map<Holder<Biome>, Integer> counts = new HashMap<>();
		int samples = 0;
		for (long seed = 1; seed <= 4; seed++) {
			RandomState random = RandomState.createForTesting(
				registries.lookupOrThrow(Registries.NOISE), seed, registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value()
			);
			var biomes = source.createUncachedResolver(random);
			for (int x = -6000; x <= 6000; x += 100) {
				for (int z = -6000; z <= 6000; z += 100) {
					counts.merge(biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(200), QuartPos.fromBlock(z)), 1, Integer::sum);
					samples++;
				}
			}
		}

		for (ResourceKey<Biome> cave : OverworldLayout.CAVES) {
			helper.assertTrue(registries.lookupOrThrow(Registries.BIOME).getOrThrow(cave).is(BiomeTags.IS_OVERWORLD), cave + " is not tagged as an Overworld biome");
			int found = 0;
			RandomState random = RandomState.createForTesting(
				registries.lookupOrThrow(Registries.NOISE), 1, registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value()
			);
			var biomes = source.createUncachedResolver(random);
			StringBuilder levels = new StringBuilder();
			for (int y : new int[] {60, 40, 20, 0, -20, -40, -58}) {
				int here = 0;
				for (int x = -6000; x <= 6000; x += 150) {
					for (int z = -6000; z <= 6000; z += 150) {
						here += biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)).is(cave) ? 1 : 0;
					}
				}
				found += here;
				levels.append(" %d:%.1f%%".formatted(y, here / 65.61));
			}
			BigFatWorld.LOGGER.info("Cave {}{}", cave.identifier().getPath(), levels);
			helper.assertTrue(found > 60, cave + " is too rare: " + found);
		}

		StringBuilder report = new StringBuilder("Biomes:");
		int all = samples;
		counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue())
			.forEach(e -> report.append(" %s %.1f%%".formatted(e.getKey().unwrapKey().orElseThrow().identifier().getPath(), 100.0 * e.getValue() / all)));
		BigFatWorld.LOGGER.info(report.toString());
		for (ResourceKey<Biome> biome : OverworldLayout.ALL) {
			int found = counts.entrySet().stream().filter(e -> e.getKey().is(biome)).mapToInt(Map.Entry::getValue).sum();
			helper.assertTrue(found > samples / 2000, biome + " is too rare: " + found + " of " + samples);
		}
		helper.succeed();
	}

	@GameTest
	public void onlyOneWorldTypeIsOffered(GameTestHelper helper) {
		var presets = helper.getLevel().registryAccess().lookupOrThrow(Registries.WORLD_PRESET);
		for (var tag : List.of(net.minecraft.tags.WorldPresetTags.NORMAL, net.minecraft.tags.WorldPresetTags.EXTENDED)) {
			var offered = presets.getOrThrow(tag).stream().map(p -> p.unwrapKey().orElseThrow()).toList();
			helper.assertTrue(offered.equals(List.of(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL)), tag + " offers " + offered);
		}
		helper.succeed();
	}

	@GameTest
	public void everySaplingGrowsIntoItsTree(GameTestHelper helper) {
		Map<Block, Block> trees = new HashMap<>(Map.of(
			WorldBlocks.PALM_SAPLING, WorldBlocks.PALM_LEAVES, WorldBlocks.RUBBERWOOD_SAPLING, WorldBlocks.RUBBERWOOD_LEAVES,
			WorldBlocks.JUNIPER_SAPLING, WorldBlocks.JUNIPER_LEAVES, WorldBlocks.WISTERIA_SAPLING, WorldBlocks.WISTERIA_LEAVES,
			WorldBlocks.LUMEN_SAPLING, WorldBlocks.LUMEN_LEAVES
		));
		trees.putAll(Map.of(
			WorldBlocks.WILLOW_SAPLING, WorldBlocks.WILLOW_LEAVES, WorldBlocks.APPLE_SAPLING, WorldBlocks.APPLE_LEAVES,
			WorldBlocks.PEAR_SAPLING, WorldBlocks.PEAR_LEAVES, WorldBlocks.PLUM_SAPLING, WorldBlocks.PLUM_LEAVES,
			WorldBlocks.LARCH_SAPLING, WorldBlocks.LARCH_LEAVES, WorldBlocks.MAPLE_SAPLING, WorldBlocks.ORANGE_MAPLE_LEAVES
		));
		var level = helper.getLevel();
		// Far above the other tests, so that wide crowns cannot touch them.
		BlockPos base = helper.absolutePos(MIDDLE).above(60);
		trees.forEach((sapling, leaves) -> {
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, 0, -9), base.offset(9, 20, 9))) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
			}
			level.setBlock(base.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
			for (int attempt = 0; attempt < 40 && !level.getBlockState(base).is(net.minecraft.tags.BlockTags.LOGS); attempt++) {
				level.setBlock(base, sapling.defaultBlockState().setValue(SaplingBlock.STAGE, 1), 2);
				((SaplingBlock)sapling).advanceTree(level, base, level.getBlockState(base), level.getRandom());
			}
			boolean found = false;
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, 0, -9), base.offset(9, 20, 9))) {
				found |= level.getBlockState(pos).is(leaves) || leaves == WorldBlocks.ORANGE_MAPLE_LEAVES && level.getBlockState(pos).is(WorldBlocks.RED_MAPLE_LEAVES);
			}
			helper.assertTrue(found, sapling + " did not grow");
		});
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, -1, -9), base.offset(9, 20, 9))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		}
		helper.succeed();
	}

	@GameTest
	public void ripeFruitIsPickedAndGrowsBack(GameTestHelper helper) {
		helper.setBlock(MIDDLE, WorldBlocks.PEAR_LEAVES.defaultBlockState().setValue(FruitLeavesBlock.AGE, FruitLeavesBlock.RIPE));
		helper.useBlock(MIDDLE);
		helper.assertBlockProperty(MIDDLE, FruitLeavesBlock.AGE, 0);
		helper.assertItemEntityPresent(WorldItems.PEAR);
		helper.succeed();
	}

	@GameTest
	public void axeStripsWillow(GameTestHelper helper) {
		helper.setBlock(MIDDLE, WorldBlocks.WILLOW.log);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		BlockPos pos = helper.absolutePos(MIDDLE);
		var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
		helper.assertBlockPresent(WorldBlocks.WILLOW.strippedLog, MIDDLE);
		helper.succeed();
	}

	@GameTest
	public void everyBlockHasDropsAndEveryItemAName(GameTestHelper helper) {
		List<String> missing = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("bigfatmod")) {
				var table = block.getLootTable().map(key -> helper.getLevel().getServer().reloadableRegistries().getLootTable(key)).orElse(LootTable.EMPTY);
				if (table == LootTable.EMPTY && block != WorldBlocks.RICH_TIN_ORE) {
					// Raw tin is an item of the technology part, which is not here.
					missing.add(block.toString());
				}
			}
		}
		helper.assertTrue(missing.isEmpty(), "no drops: " + missing);
		for (Item item : WorldItems.all()) {
			String name = new ItemStack(item).getHoverName().getString();
			helper.assertTrue(!name.contains("bigfatmod"), "no name: " + name);
		}
		helper.succeed();
	}

	@GameTest
	public void recipesWork(GameTestHelper helper) {
		Item stone = Items.COBBLESTONE;
		Item thatchGrass = WorldBlocks.THATCH_GRASS.asItem();
		assertCrafts(helper, WorldBlocks.THATCH.asItem(), 1, 2, 2, thatchGrass, thatchGrass, thatchGrass, thatchGrass);
		assertCrafts(helper, WorldBlocks.WILLOW.planks.asItem(), 4, 1, 1, WorldBlocks.WILLOW.strippedWood.asItem());
		assertCrafts(helper, WorldBlocks.LOW_STONE_WALL.asItem(), 8, 3, 2, stone, Items.AIR, stone, stone, stone, stone);
		assertCrafts(helper, WorldBlocks.FLOWERING_HEDGE.asItem(), 1, 2, 1, WorldBlocks.HEDGE.asItem(), WorldBlocks.BLUEBELLS.asItem());
		Item planks = WorldBlocks.WILLOW.planks.asItem();
		assertCrafts(helper, Items.CRAFTING_TABLE, 1, 2, 2, planks, planks, planks, planks);
		helper.succeed();
	}

	@GameTest
	public void cottageIsComplete(GameTestHelper helper) {
		var level = helper.getLevel();
		var template = level.getStructureTemplateManager().get(BigFatWorld.id("cottage/cottage")).orElseThrow();
		BlockPos corner = helper.absolutePos(BlockPos.ZERO).above(100);
		template.placeInWorld(level, corner, corner, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), level.getRandom(), 2);
		Map<Block, BlockPos> found = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(template.getSize()))) {
			found.put(level.getBlockState(pos).getBlock(), pos.immutable());
			level.getBlockEntity(pos);
		}
		for (Block block : new Block[] {
			WorldBlocks.WILLOW.door, WorldBlocks.THATCH_STAIRS, WorldBlocks.LOW_STONE_WALL, WorldBlocks.WILLOW.fenceGate, Blocks.CHEST, Blocks.LANTERN, Blocks.CARROTS
		}) {
			helper.assertTrue(found.containsKey(block), "the cottage has no " + block);
		}
		var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(found.get(Blocks.CHEST));
		helper.assertTrue(chest.getLootTable() != null, "the cottage chest is empty");
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(template.getSize()))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
		}
		helper.succeed();
	}

	@GameTest
	public void ripeCranberriesArePicked(GameTestHelper helper) {
		helper.setBlock(MIDDLE.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(MIDDLE, WorldBlocks.CRANBERRY_MAT.defaultBlockState().setValue(CranberryBlock.AGE, CranberryBlock.RIPE));
		helper.useBlock(MIDDLE);
		helper.assertBlockProperty(MIDDLE, CranberryBlock.AGE, 0);
		helper.assertItemEntityPresent(WorldItems.CRANBERRIES);
		helper.succeed();
	}

	@GameTest
	public void everyWoodSetWorks(GameTestHelper helper) {
		for (WoodSet wood : WorldBlocks.WOODS) {
			Item planks = wood.planks.asItem();
			assertCrafts(helper, planks, 4, 1, 1, wood.log.asItem());
			assertCrafts(helper, wood.door.asItem(), 3, 2, 3, planks, planks, planks, planks, planks, planks);
			helper.assertTrue(wood.log.defaultBlockState().is(net.minecraft.tags.BlockTags.LOGS), wood.name + " is not tagged as a log");
		}
		helper.succeed();
	}

	@GameTest
	public void meteoritesFallInTheLandOfTheGameToo(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		var meteorites = ResourceKey.create(Registries.PLACED_FEATURE, BigFatWorld.id("meteorites"));
		for (var biome : List.of(Biomes.PLAINS, Biomes.TAIGA, OverworldLayout.METEOR_FIELDS)) {
			helper.assertTrue(biomes.getOrThrow(biome).value().getGenerationSettings().features().stream().anyMatch(step -> step.stream().anyMatch(f -> f.is(meteorites))), biome + " has no meteorites");
		}
		helper.succeed();
	}

	@GameTest
	public void everyBuildingLoads(GameTestHelper helper) {
		for (String name : List.of("windmill", "standing_stones", "lighthouse", "workshop", "hot_spring_bath", "wreck", "engine")) {
			var template = helper.getLevel().getStructureTemplateManager().get(BigFatWorld.id(name + "/" + name)).orElseThrow();
			helper.assertTrue(template.getSize().getY() > 4, name + " is empty");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void hotSpringHeals(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 1, 1))) {
			helper.setBlock(pos, pos.equals(MIDDLE.above()) ? Blocks.WATER : pos.equals(MIDDLE) ? WorldBlocks.HOT_SPRING_STONE : Blocks.GLASS);
		}
		var pig = helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, MIDDLE.above());
		helper.succeedWhen(() -> {
			com.extractmaps.bigfatmod.world.block.HotSpringStoneBlock.soak(pig);
			helper.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "the pig does not heal");
		});
	}

	@GameTest
	public void hotSpringsDoNotFreeze(GameTestHelper helper) {
		var snowy = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS).value();
		helper.setBlock(MIDDLE, Blocks.STONE);
		helper.setBlock(MIDDLE.above(), Blocks.WATER);
		helper.assertTrue(snowy.shouldFreeze(helper.getLevel(), helper.absolutePos(MIDDLE.above()), false), "normal water should freeze");
		helper.setBlock(MIDDLE, WorldBlocks.HOT_SPRING_STONE);
		helper.assertFalse(snowy.shouldFreeze(helper.getLevel(), helper.absolutePos(MIDDLE.above()), false), "the hot spring freezes");
		helper.succeed();
	}

	@GameTest
	public void everyStoneSetWorks(GameTestHelper helper) {
		for (StoneSet set : WorldBlocks.STONES) {
			Item stone = set.stone.asItem();
			assertCrafts(helper, set.bricks.asItem(), 4, 2, 2, stone, stone, stone, stone);
			for (Block block : BuiltInRegistries.BLOCK) {
				var id = BuiltInRegistries.BLOCK.getKey(block);
				if (id.getNamespace().equals("bigfatmod") && id.getPath().startsWith(set.name)) {
					helper.assertTrue(block.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), block + " cannot be mined with a pickaxe");
				}
			}
		}
		helper.succeed();
	}

	private static void assertCrafts(GameTestHelper helper, Item expected, int count, int width, int height, Item... items) {
		CraftingInput input = CraftingInput.of(width, height, java.util.Arrays.stream(items).map(ItemStack::new).toList());
		ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(expected) && result.getCount() == count, "crafted " + result + " instead of " + count + " " + expected);
	}
}
