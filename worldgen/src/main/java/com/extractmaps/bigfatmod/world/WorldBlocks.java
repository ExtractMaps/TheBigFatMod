package com.extractmaps.bigfatmod.world;

import com.extractmaps.bigfatmod.world.block.CaveSproutBlock;
import com.extractmaps.bigfatmod.world.block.CranberryBlock;
import com.extractmaps.bigfatmod.world.block.FruitLeavesBlock;
import com.extractmaps.bigfatmod.world.block.GroundDetailBlock;
import com.extractmaps.bigfatmod.world.block.HedgeBlock;
import com.extractmaps.bigfatmod.world.block.HotSpringStoneBlock;
import com.extractmaps.bigfatmod.world.block.LowWallBlock;
import com.extractmaps.bigfatmod.world.block.ReedsBlock;
import com.extractmaps.bigfatmod.world.block.SteamVentBlock;
import com.extractmaps.bigfatmod.world.block.ThatchGrassBlock;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class WorldBlocks {
	public static final WoodSet WILLOW = new WoodSet("willow", MapColor.TERRACOTTA_LIGHT_GREEN, MapColor.COLOR_BROWN);
	public static final WoodSet MAPLE = new WoodSet("maple", MapColor.TERRACOTTA_ORANGE, MapColor.TERRACOTTA_BROWN);
	public static final WoodSet LARCH = new WoodSet("larch", MapColor.TERRACOTTA_PINK, MapColor.COLOR_BROWN);
	public static final WoodSet PALM = new WoodSet("palm", MapColor.SAND, MapColor.TERRACOTTA_YELLOW);
	public static final WoodSet RUBBERWOOD = new WoodSet("rubberwood", MapColor.TERRACOTTA_WHITE, MapColor.COLOR_LIGHT_GRAY);
	public static final WoodSet WISTERIA = new WoodSet("wisteria", MapColor.TERRACOTTA_MAGENTA, MapColor.COLOR_GRAY);
	public static final WoodSet LUMEN = new WoodSet("lumen", MapColor.COLOR_LIGHT_BLUE, MapColor.COLOR_BLUE);
	public static final List<WoodSet> WOODS = List.of(WILLOW, MAPLE, LARCH, PALM, RUBBERWOOD, WISTERIA, LUMEN);

	public static final StoneSet CHALK = new StoneSet("chalk", MapColor.QUARTZ, 1.0F);
	public static final StoneSet OCHRE_STONE = new StoneSet("ochre_stone", MapColor.COLOR_YELLOW, 1.2F);
	public static final StoneSet CINDER_ROCK = new StoneSet("cinder_rock", MapColor.COLOR_BLACK, 1.5F);
	public static final StoneSet METEOR_ROCK = new StoneSet("meteor_rock", MapColor.TERRACOTTA_PURPLE, 3.0F);
	public static final List<StoneSet> STONES = List.of(CHALK, OCHRE_STONE, CINDER_ROCK, METEOR_ROCK);
	public static final Block SALT_CRUST = register(
		"salt_crust", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).instrument(NoteBlockInstrument.SNARE).strength(0.6F).sound(BlockSoundSets.CALCITE)
	);
	public static final Block STEAM_VENT = register(
		"steam_vent", SteamVentBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
			.isValidSpawn((state, level, pos, type) -> false)
	);
	public static final Block HOT_SPRING_STONE = register(
		"hot_spring_stone", HotSpringStoneBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
			.lightLevel(state -> 4)
	);

	public static final Block WILLOW_LEAVES = register(
		"willow_leaves", p -> new TintedParticleLeavesBlock(0.02F, p), Blocks.leavesProperties(BlockSoundSets.GRASS)
	);
	public static final Block WILLOW_STRANDS = register("willow_strands", HangingMossBlock::new, plant().sound(BlockSoundSets.GRASS).ignitedByLava());
	public static final Block WILLOW_SAPLING = sapling("willow");
	public static final Block POTTED_WILLOW_SAPLING = potted("willow_sapling", WILLOW_SAPLING);

	public static final Block RED_MAPLE_LEAVES = autumnLeaves("red_maple_leaves", MapColor.COLOR_RED, 0.03F);
	public static final Block ORANGE_MAPLE_LEAVES = autumnLeaves("orange_maple_leaves", MapColor.COLOR_ORANGE, 0.03F);
	public static final Block MAPLE_SAPLING = sapling("maple");
	public static final Block POTTED_MAPLE_SAPLING = potted("maple_sapling", MAPLE_SAPLING);
	public static final Block LARCH_LEAVES = autumnLeaves("larch_leaves", MapColor.GOLD, 0.02F);
	public static final Block LARCH_SAPLING = sapling("larch");
	public static final Block POTTED_LARCH_SAPLING = potted("larch_sapling", LARCH_SAPLING);

	public static final Block HOARFROST_LEAVES = autumnLeaves("hoarfrost_leaves", MapColor.ICE, 0.01F);

	public static final Block PALM_LEAVES = autumnLeaves("palm_leaves", MapColor.PLANT, 0.0F);
	public static final Block PALM_SAPLING = sapling("palm");
	public static final Block POTTED_PALM_SAPLING = potted("palm_sapling", PALM_SAPLING);
	public static final Block RUBBERWOOD_LEAVES = autumnLeaves("rubberwood_leaves", MapColor.PLANT, 0.01F);
	public static final Block RUBBERWOOD_SAPLING = sapling("rubberwood");
	public static final Block POTTED_RUBBERWOOD_SAPLING = potted("rubberwood_sapling", RUBBERWOOD_SAPLING);
	public static final Block JUNIPER_LEAVES = autumnLeaves("juniper_leaves", MapColor.TERRACOTTA_LIGHT_GREEN, 0.01F);
	public static final Block JUNIPER_SAPLING = sapling("juniper");
	public static final Block POTTED_JUNIPER_SAPLING = potted("juniper_sapling", JUNIPER_SAPLING);

	public static final Block WISTERIA_LEAVES = autumnLeaves("wisteria_leaves", MapColor.COLOR_PURPLE, 0.03F);
	public static final Block WISTERIA_STRANDS = register(
		"wisteria_strands", HangingMossBlock::new, plant().mapColor(MapColor.COLOR_PURPLE).sound(BlockSoundSets.GRASS).ignitedByLava()
	);
	public static final Block WISTERIA_SAPLING = sapling("wisteria");
	public static final Block POTTED_WISTERIA_SAPLING = potted("wisteria_sapling", WISTERIA_SAPLING);

	public static final Block GLOWCAP_BLOCK = register(
		"glowcap_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.3F).sound(BlockSoundSets.SHROOMLIGHT).lightLevel(state -> 11)
	);
	public static final Block GLOWCAP_STEM = register(
		"glowcap_stem", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.4F).sound(BlockSoundSets.WOOD)
	);
	public static final Block GLOWCAP = register("glowcap", CaveSproutBlock::new, glowing(MapColor.COLOR_CYAN, 7));
	public static final Block PALE_SPROUT = register("pale_sprout", CaveSproutBlock::new, glowing(MapColor.COLOR_LIGHT_GREEN, 6));
	public static final Block GLIMMER_LILY = register(
		"glimmer_lily", LilyPadBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).instabreak().sound(BlockSoundSets.LILY_PAD).noOcclusion().pushReaction(PushReaction.POPPED).lightLevel(state -> 10)
	);
	public static final Block HOLLOW_STONE = register(
		"hollow_stone", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.GLOW_LICHEN).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(2.0F, 6.0F)
			.sound(BlockSoundSets.DEEPSLATE).lightLevel(state -> 3)
	);
	public static final Block RICH_TIN_ORE = register(
		"rich_tin_ore", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0F, 3.0F)
	);

	public static final Block LUMEN_LEAVES = register(
		"lumen_leaves", p -> new TintedParticleLeavesBlock(0.02F, p), Blocks.leavesProperties(BlockSoundSets.GRASS).mapColor(MapColor.COLOR_BLUE).lightLevel(state -> 5)
	);
	public static final Block LUMEN_STRANDS = register(
		"lumen_strands", HangingMossBlock::new, plant().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(BlockSoundSets.GRASS).lightLevel(state -> 8)
	);
	public static final Block LUMEN_SAPLING = sapling("lumen");
	public static final Block POTTED_LUMEN_SAPLING = potted("lumen_sapling", LUMEN_SAPLING);
	public static final Block LUMEN_MOSS = register(
		"lumen_moss", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).strength(0.5F).sound(BlockSoundSets.MOSS).lightLevel(state -> 2)
	);
	public static final Block LUMEN_BULB = register("lumen_bulb", CaveSproutBlock::new, glowing(MapColor.COLOR_MAGENTA, 9));
	public static final Block LUMEN_GRASS = register("lumen_grass", CaveSproutBlock::new, glowing(MapColor.COLOR_LIGHT_BLUE, 3).replaceable());

	public static final Block NOVIUM_ORE = register(
		"novium_ore", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(5.0F, 6.0F).lightLevel(state -> 6)
	);
	public static final Block NOVIUM_BLOCK = register(
		"novium_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).requiresCorrectToolForDrops().strength(5.0F, 9.0F).sound(BlockSoundSets.NETHERITE_BLOCK)
	);
	public static final Block HULL_PLATING = register("hull_plating", Block::new, hull());
	public static final Block SCORCHED_HULL = register("scorched_hull", Block::new, hull().mapColor(MapColor.COLOR_GRAY));
	public static final Block HULL_LIGHT = register("hull_light", Block::new, hull().lightLevel(state -> 13));
	public static final Block ASH = register(
		"ash", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.5F).sound(BlockSoundSets.SAND)
	);
	public static final Block SKY_CRYSTAL = register(
		"sky_crystal", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.5F).sound(BlockSoundSets.AMETHYST_BLOCK).requiresCorrectToolForDrops().lightLevel(state -> 8)
	);
	public static final Block SKY_SHARDS = register("sky_shards", CaveSproutBlock::new, glowing(MapColor.COLOR_CYAN, 6).sound(BlockSoundSets.AMETHYST_CLUSTER));

	public static final Block APPLE_LEAVES = fruitLeaves("apple_leaves", p -> new FruitLeavesBlock(() -> Items.APPLE, p));
	public static final Block PEAR_LEAVES = fruitLeaves("pear_leaves", p -> new FruitLeavesBlock(() -> WorldItems.PEAR, p));
	public static final Block PLUM_LEAVES = fruitLeaves("plum_leaves", p -> new FruitLeavesBlock(() -> WorldItems.PLUM, p));
	public static final Block APPLE_SAPLING = sapling("apple");
	public static final Block PEAR_SAPLING = sapling("pear");
	public static final Block PLUM_SAPLING = sapling("plum");
	public static final Block POTTED_APPLE_SAPLING = potted("apple_sapling", APPLE_SAPLING);
	public static final Block POTTED_PEAR_SAPLING = potted("pear_sapling", PEAR_SAPLING);
	public static final Block POTTED_PLUM_SAPLING = potted("plum_sapling", PLUM_SAPLING);

	public static final Block HEDGE = register("hedge", HedgeBlock::new, hedge());
	public static final Block FLOWERING_HEDGE = register("flowering_hedge", HedgeBlock::new, hedge());
	public static final Block LOW_STONE_WALL = register(
		"low_stone_wall", LowWallBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
	);

	public static final Block BLUEBELLS = register(
		"bluebells", p -> new FlowerBlock(MobEffects.NIGHT_VISION, 5.0F, p), plant().instabreak().offsetType(BlockBehaviour.OffsetType.XZ)
	);
	public static final Block POTTED_BLUEBELLS = potted("bluebells", BLUEBELLS);
	public static final Block CLOVER = register("clover", p -> new FlowerBedBlock(p, 3), plant().sound(BlockSoundSets.PINK_PETALS));
	public static final Block REEDS = register("reeds", ReedsBlock::new, plant().instabreak().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block THATCH_GRASS = register(
		"thatch_grass", ThatchGrassBlock::new,
		plant().mapColor(MapColor.COLOR_YELLOW).replaceable().instabreak().ignitedByLava().offsetType(BlockBehaviour.OffsetType.XYZ)
	);

	public static final Block HEATHER = register(
		"heather", ThatchGrassBlock::new, plant().mapColor(MapColor.COLOR_MAGENTA).instabreak().ignitedByLava().offsetType(BlockBehaviour.OffsetType.XZ)
	);
	public static final Block POTTED_HEATHER = potted("heather", HEATHER);
	public static final Block CRANBERRY_MAT = register("cranberry_mat", CranberryBlock::new, plant().instabreak().randomTicks());

	public static final Block THATCH = register("thatch", Block::new, thatch());
	public static final Block THATCH_STAIRS = register("thatch_stairs", p -> new StairBlock(THATCH.defaultBlockState(), p), thatch());
	public static final Block THATCH_SLAB = register("thatch_slab", SlabBlock::new, thatch());

	public static final Block FROSTFERN = register(
		"frostfern", ThatchGrassBlock::new, plant().mapColor(MapColor.ICE).instabreak().offsetType(BlockBehaviour.OffsetType.XZ)
	);
	public static final Block POTTED_FROSTFERN = potted("frostfern", FROSTFERN);
	public static final Block GIANT_FERN = register("giant_fern", ThatchGrassBlock::new, plant().instabreak().ignitedByLava().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block LOTUS = register(
		"lotus", LilyPadBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).instabreak().sound(BlockSoundSets.LILY_PAD).noOcclusion().pushReaction(PushReaction.POPPED)
	);
	public static final Block DRIFTWOOD = register(
		"driftwood", RotatedPillarBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(1.5F).sound(BlockSoundSets.WOOD).ignitedByLava()
	);
	public static final Block PEBBLES = register("pebbles", GroundDetailBlock::new, detail(MapColor.STONE).sound(BlockSoundSets.STONE));
	public static final Block STARFISH = register("starfish", GroundDetailBlock::new, detail(MapColor.COLOR_ORANGE).sound(BlockSoundSets.CORAL_BLOCK));

	private WorldBlocks() {
	}

	public static void init() {
		WOODS.forEach(WoodSet::addBlockEntities);
	}

	private static BlockBehaviour.Properties plant() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().sound(BlockSoundSets.GRASS).pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties detail(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).noCollision().instabreak().pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties glowing(MapColor color, int light) {
		return plant().mapColor(color).instabreak().lightLevel(state -> light);
	}

	private static BlockBehaviour.Properties hull() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 9.0F).sound(BlockSoundSets.NETHERITE_BLOCK);
	}

	private static BlockBehaviour.Properties hedge() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.4F).sound(BlockSoundSets.GRASS).noOcclusion().ignitedByLava()
			.isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false);
	}

	private static BlockBehaviour.Properties thatch() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).instrument(NoteBlockInstrument.BANJO).strength(0.5F).sound(BlockSoundSets.GRASS).ignitedByLava();
	}

	/** Leaves that keep their own colour everywhere and drop a few while you watch. */
	private static Block autumnLeaves(String name, MapColor color, float falling) {
		return register(name, p -> new TintedParticleLeavesBlock(falling, p), Blocks.leavesProperties(BlockSoundSets.GRASS).mapColor(color));
	}

	private static Block fruitLeaves(String name, Function<BlockBehaviour.Properties, Block> factory) {
		return register(name, factory, Blocks.leavesProperties(BlockSoundSets.GRASS));
	}

	/** A sapling that grows into the feature with the same name as its tree. */
	private static Block sapling(String tree) {
		ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, BigFatWorld.id(tree + "_tree"));
		TreeGrower grower = new TreeGrower(WeightedList.of(feature), WeightedList.of(), WeightedList.of(), feature);
		return register(tree + "_sapling", p -> new SaplingBlock(grower, p) {
			@Override
			protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
				return super.mayPlaceOn(state, level, pos) || tree.equals("palm") && state.is(BlockTags.SAND);
			}
		}, plant().randomTicks().instabreak());
	}

	private static Block potted(String plant, Block content) {
		return register("potted_" + plant, p -> new FlowerPotBlock(content, p), Blocks.flowerPotProperties());
	}

	static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, BigFatWorld.id(name)), factory, properties);
	}
}
