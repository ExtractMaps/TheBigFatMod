package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.tech.ClutchBlockEntity;
import com.extractmaps.bigfatmod.tech.CogBlockEntity;
import com.extractmaps.bigfatmod.tech.GearboxBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.extractmaps.bigfatmod.tech.MillstoneBlockEntity;
import com.extractmaps.bigfatmod.tech.ShaftBlockEntity;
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
	public static final BlockEntityType<MillstoneBlockEntity> MILLSTONE = register("millstone", MillstoneBlockEntity::new, ModBlocks.MILLSTONE);

	private ModBlockEntities() {
	}

	public static void init() {
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(blocks)));
	}
}
