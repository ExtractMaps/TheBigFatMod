package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingBlock;
import com.extractmaps.bigfatmod.tech.BeltBlock;
import com.extractmaps.bigfatmod.tech.ClutchBlock;
import com.extractmaps.bigfatmod.tech.CogBlock;
import com.extractmaps.bigfatmod.tech.DrillBlock;
import com.extractmaps.bigfatmod.tech.GearboxBlock;
import com.extractmaps.bigfatmod.tech.HandCrankBlock;
import com.extractmaps.bigfatmod.tech.HatchBlock;
import com.extractmaps.bigfatmod.tech.SawBlock;
import com.extractmaps.bigfatmod.tech.ShaftBlock;
import com.extractmaps.bigfatmod.tech.TapperBlock;
import com.extractmaps.bigfatmod.tech.WaterWheelBlock;
import com.extractmaps.bigfatmod.tech.WindmillHubBlock;
import com.extractmaps.bigfatmod.tech.WindmillSailBlock;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;

public final class ModBlocks {
	public static final Block TIN_ORE = register("tin_ore", Block::new, stone(MapColor.STONE).strength(3.0F, 3.0F));
	public static final Block DEEPSLATE_TIN_ORE = register(
		"deepslate_tin_ore", Block::new, stone(MapColor.DEEPSLATE).strength(4.5F, 3.0F).sound(BlockSoundSets.DEEPSLATE)
	);
	public static final Block TIMBER_FRAME = register("timber_frame", Block::new, wood());
	public static final Block SHAFT = register("shaft", ShaftBlock::new, metal().strength(1.5F).noOcclusion());
	public static final Block SMALL_COG = register("small_cog", p -> new CogBlock(false, p), metal().strength(1.5F).noOcclusion());
	public static final Block LARGE_COG = register("large_cog", p -> new CogBlock(true, p), wood().strength(1.5F).noOcclusion());
	public static final Block GEARBOX = register("gearbox", GearboxBlock::new, wood().noOcclusion());
	public static final Block CLUTCH = register("clutch", ClutchBlock::new, wood().noOcclusion());
	public static final Block HAND_CRANK = register("hand_crank", HandCrankBlock::new, wood().strength(1.5F).noOcclusion());
	public static final Block WATER_WHEEL = register("water_wheel", WaterWheelBlock::new, wood().noOcclusion());
	public static final Block WINDMILL_HUB = register("windmill_hub", WindmillHubBlock::new, wood().noOcclusion());
	public static final Block WINDMILL_SAIL = register("windmill_sail", WindmillSailBlock::new, wood().strength(0.8F).sound(BlockSoundSets.WOOL).noOcclusion());
	public static final Block MILLSTONE = register(
		"millstone",
		p -> new ProcessingBlock(Machine.MILLSTONE, Shapes.or(Block.box(0, 0, 0, 16, 9, 16), Block.box(1, 9, 1, 15, 14, 15), Block.box(6, 14, 6, 10, 16, 10)), p),
		wood().strength(2.5F).noOcclusion()
	);
	public static final Block PRESS = register("press", p -> new ProcessingBlock(Machine.PRESS, Shapes.block(), p), wood().strength(2.5F).noOcclusion());
	public static final Block MIXER = register("mixer", p -> new ProcessingBlock(Machine.MIXER, Shapes.block(), p), wood().strength(2.5F).noOcclusion());
	public static final Block SAW = register("saw", SawBlock::new, wood().strength(2.5F).noOcclusion());
	public static final Block DRILL = register("drill", DrillBlock::new, wood().strength(2.5F).noOcclusion());
	public static final Block BELT = register("belt", BeltBlock::new, wood().strength(0.8F).sound(BlockSoundSets.WOOL).noOcclusion());
	public static final Block HATCH = register("hatch", HatchBlock::new, metal().strength(2.0F).noOcclusion());
	public static final Block TAPPER = register("tapper", TapperBlock::new, metal().strength(1.0F).noOcclusion());

	private ModBlocks() {
	}

	public static void init() {
	}

	private static BlockBehaviour.Properties stone(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD);
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(BlockSoundSets.COPPER);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, BigFatMod.id(name)), factory, properties);
	}
}
