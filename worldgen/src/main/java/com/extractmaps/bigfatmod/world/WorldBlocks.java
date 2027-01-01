package com.extractmaps.bigfatmod.world;

import com.extractmaps.bigfatmod.world.block.FruitLeavesBlock;
import com.extractmaps.bigfatmod.world.block.HedgeBlock;
import com.extractmaps.bigfatmod.world.block.LowWallBlock;
import com.extractmaps.bigfatmod.world.block.ReedsBlock;
import com.extractmaps.bigfatmod.world.block.ThatchGrassBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class WorldBlocks {
	public static final WoodType WILLOW = new WoodTypeBuilder().build(BigFatWorld.id("willow"), BlockSetType.DEFAULT_WOOD);

	public static final Block WILLOW_PLANKS = register("willow_planks", Block::new, wood());
	public static final Block WILLOW_LOG = register(
		"willow_log", RotatedPillarBlock::new, Blocks.logProperties(MapColor.TERRACOTTA_LIGHT_GREEN, MapColor.COLOR_BROWN, BlockSoundSets.WOOD)
	);
	public static final Block STRIPPED_WILLOW_LOG = register(
		"stripped_willow_log", RotatedPillarBlock::new,
		Blocks.logProperties(MapColor.TERRACOTTA_LIGHT_GREEN, MapColor.TERRACOTTA_LIGHT_GREEN, BlockSoundSets.WOOD)
	);
	public static final Block WILLOW_WOOD = register("willow_wood", RotatedPillarBlock::new, wood().mapColor(MapColor.COLOR_BROWN).strength(2.0F));
	public static final Block STRIPPED_WILLOW_WOOD = register("stripped_willow_wood", RotatedPillarBlock::new, wood().strength(2.0F));
	public static final Block WILLOW_LEAVES = register(
		"willow_leaves", p -> new TintedParticleLeavesBlock(0.02F, p), Blocks.leavesProperties(BlockSoundSets.GRASS)
	);
	public static final Block WILLOW_STRANDS = register("willow_strands", HangingMossBlock::new, plant().sound(BlockSoundSets.GRASS).ignitedByLava());
	public static final Block WILLOW_SAPLING = sapling("willow");
	public static final Block POTTED_WILLOW_SAPLING = potted("willow_sapling", WILLOW_SAPLING);
	public static final Block WILLOW_STAIRS = register("willow_stairs", p -> new StairBlock(WILLOW_PLANKS.defaultBlockState(), p), wood());
	public static final Block WILLOW_SLAB = register("willow_slab", SlabBlock::new, wood());
	public static final Block WILLOW_FENCE = register("willow_fence", FenceBlock::new, wood());
	public static final Block WILLOW_FENCE_GATE = register("willow_fence_gate", p -> new FenceGateBlock(WILLOW, p), wood().forceSolidOn());
	public static final Block WILLOW_DOOR = register(
		"willow_door", p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p), wood().strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED)
	);
	public static final Block WILLOW_TRAPDOOR = register(
		"willow_trapdoor", p -> new TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p),
		wood().strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false)
	);
	public static final Block WILLOW_PRESSURE_PLATE = register(
		"willow_pressure_plate", p -> new PressurePlateBlock(BlockSetType.DEFAULT_WOOD, p),
		wood().forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED)
	);
	public static final Block WILLOW_BUTTON = register("willow_button", p -> new ButtonBlock(BlockSetType.DEFAULT_WOOD, 30, p), Blocks.buttonProperties());
	public static final Block WILLOW_SIGN = register("willow_sign", p -> new StandingSignBlock(WILLOW, p), wood().forceSolidOn().noCollision().strength(1.0F));
	public static final Block WILLOW_WALL_SIGN = register("willow_wall_sign", p -> new WallSignBlock(WILLOW, p), onWall(WILLOW_SIGN));
	public static final Block WILLOW_HANGING_SIGN = register(
		"willow_hanging_sign", p -> new CeilingHangingSignBlock(WILLOW, p), wood().forceSolidOn().noCollision().strength(1.0F)
	);
	public static final Block WILLOW_WALL_HANGING_SIGN = register(
		"willow_wall_hanging_sign", p -> new WallHangingSignBlock(WILLOW, p), onWall(WILLOW_HANGING_SIGN)
	);
	public static final Block WILLOW_SHELF = register("willow_shelf", ShelfBlock::new, wood().sound(BlockSoundSets.SHELF));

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

	public static final Block THATCH = register("thatch", Block::new, thatch());
	public static final Block THATCH_STAIRS = register("thatch_stairs", p -> new StairBlock(THATCH.defaultBlockState(), p), thatch());
	public static final Block THATCH_SLAB = register("thatch_slab", SlabBlock::new, thatch());

	private WorldBlocks() {
	}

	public static void init() {
		BlockEntityTypes.SIGN.addValidBlock(WILLOW_SIGN);
		BlockEntityTypes.SIGN.addValidBlock(WILLOW_WALL_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(WILLOW_HANGING_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(WILLOW_WALL_HANGING_SIGN);
		BlockEntityTypes.SHELF.addValidBlock(WILLOW_SHELF);
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.TERRACOTTA_LIGHT_GREEN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD).ignitedByLava();
	}

	private static BlockBehaviour.Properties plant() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().sound(BlockSoundSets.GRASS).pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties hedge() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.4F).sound(BlockSoundSets.GRASS).noOcclusion().ignitedByLava()
			.isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false);
	}

	private static BlockBehaviour.Properties thatch() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).instrument(NoteBlockInstrument.BANJO).strength(0.5F).sound(BlockSoundSets.GRASS).ignitedByLava();
	}

	private static BlockBehaviour.Properties onWall(Block standing) {
		return BlockBehaviour.Properties.ofFullCopy(standing).overrideLootTable(standing.getLootTable()).overrideDescription(standing.getDescriptionId());
	}

	private static Block fruitLeaves(String name, Function<BlockBehaviour.Properties, Block> factory) {
		return register(name, factory, Blocks.leavesProperties(BlockSoundSets.GRASS));
	}

	/** A sapling that grows into the feature with the same name as its tree. */
	private static Block sapling(String tree) {
		ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, BigFatWorld.id(tree + "_tree"));
		TreeGrower grower = new TreeGrower(WeightedList.of(feature), WeightedList.of(), WeightedList.of(), feature);
		return register(tree + "_sapling", p -> new SaplingBlock(grower, p), plant().randomTicks().instabreak());
	}

	private static Block potted(String plant, Block content) {
		return register("potted_" + plant, p -> new FlowerPotBlock(content, p), Blocks.flowerPotProperties());
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, BigFatWorld.id(name)), factory, properties);
	}
}
