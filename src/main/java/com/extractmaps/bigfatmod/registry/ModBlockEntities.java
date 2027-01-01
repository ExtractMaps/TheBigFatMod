package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.extractmaps.bigfatmod.tech.BeltBlockEntity;
import com.extractmaps.bigfatmod.tech.ClutchBlockEntity;
import com.extractmaps.bigfatmod.tech.CogBlockEntity;
import com.extractmaps.bigfatmod.tech.DrillBlockEntity;
import com.extractmaps.bigfatmod.tech.GearboxBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.extractmaps.bigfatmod.tech.HatchBlockEntity;
import com.extractmaps.bigfatmod.tech.SawBlockEntity;
import com.extractmaps.bigfatmod.tech.ShaftBlockEntity;
import com.extractmaps.bigfatmod.tech.TapperBlockEntity;
import com.extractmaps.bigfatmod.tech.WaterWheelBlockEntity;
import com.extractmaps.bigfatmod.tech.WindmillHubBlockEntity;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<ShaftBlockEntity> SHAFT = register("shaft", ShaftBlockEntity::new, ModBlocks.SHAFT);
	public static final BlockEntityType<CogBlockEntity> COG = register("cog", CogBlockEntity::new, ModBlocks.SMALL_COG, ModBlocks.LARGE_COG);
	public static final BlockEntityType<ClutchBlockEntity> CLUTCH = register("clutch", ClutchBlockEntity::new, ModBlocks.CLUTCH);
	public static final BlockEntityType<GearboxBlockEntity> GEARBOX = register("gearbox", GearboxBlockEntity::new, ModBlocks.GEARBOX);
	public static final BlockEntityType<HandCrankBlockEntity> HAND_CRANK = register("hand_crank", HandCrankBlockEntity::new, ModBlocks.HAND_CRANK);
	public static final BlockEntityType<WaterWheelBlockEntity> WATER_WHEEL = register("water_wheel", WaterWheelBlockEntity::new, ModBlocks.WATER_WHEEL);
	public static final BlockEntityType<WindmillHubBlockEntity> WINDMILL_HUB = register("windmill_hub", WindmillHubBlockEntity::new, ModBlocks.WINDMILL_HUB);
	public static final BlockEntityType<ProcessingBlockEntity> MILLSTONE = register("millstone", ProcessingBlockEntity::new, ModBlocks.MILLSTONE);
	public static final BlockEntityType<ProcessingBlockEntity> PRESS = register("press", ProcessingBlockEntity::new, ModBlocks.PRESS);
	public static final BlockEntityType<ProcessingBlockEntity> MIXER = register("mixer", ProcessingBlockEntity::new, ModBlocks.MIXER);
	public static final BlockEntityType<SawBlockEntity> SAW = register("saw", SawBlockEntity::new, ModBlocks.SAW);
	public static final BlockEntityType<DrillBlockEntity> DRILL = register("drill", DrillBlockEntity::new, ModBlocks.DRILL);
	public static final BlockEntityType<BeltBlockEntity> BELT = register("belt", BeltBlockEntity::new, ModBlocks.BELT);
	public static final BlockEntityType<HatchBlockEntity> HATCH = register("hatch", HatchBlockEntity::new, ModBlocks.HATCH);
	public static final BlockEntityType<TapperBlockEntity> TAPPER = register("tapper", TapperBlockEntity::new, ModBlocks.TAPPER);

	private ModBlockEntities() {
	}

	public static void init() {
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(blocks)));
	}
}
