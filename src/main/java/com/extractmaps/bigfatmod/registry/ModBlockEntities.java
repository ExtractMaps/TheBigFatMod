package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.fluid.PumpBlockEntity;
import com.extractmaps.bigfatmod.fluid.TankBlockEntity;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlockEntity;
import com.extractmaps.bigfatmod.steam.CastingTableBlockEntity;
import com.extractmaps.bigfatmod.steam.CrucibleBlockEntity;
import com.extractmaps.bigfatmod.steam.FireboxBlockEntity;
import com.extractmaps.bigfatmod.steam.StationBlockEntity;
import com.extractmaps.bigfatmod.steam.SteamEngineBlockEntity;
import com.extractmaps.bigfatmod.steam.SteamHammerBlockEntity;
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
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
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
	public static final BlockEntityType<FireboxBlockEntity> FIREBOX = register("firebox", FireboxBlockEntity::new, ModBlocks.FIREBOX);
	public static final BlockEntityType<BoilerCasingBlockEntity> BOILER_CASING = register("boiler_casing", BoilerCasingBlockEntity::new, ModBlocks.BOILER_CASING);
	public static final BlockEntityType<CrucibleBlockEntity> CRUCIBLE = register("crucible", CrucibleBlockEntity::new, ModBlocks.CRUCIBLE);
	public static final BlockEntityType<CastingTableBlockEntity> CASTING_TABLE = register("casting_table", CastingTableBlockEntity::new, ModBlocks.CASTING_TABLE);
	public static final BlockEntityType<SteamHammerBlockEntity> STEAM_HAMMER = register("steam_hammer", SteamHammerBlockEntity::new, ModBlocks.STEAM_HAMMER);
	public static final BlockEntityType<SteamEngineBlockEntity> STEAM_ENGINE = register("steam_engine", SteamEngineBlockEntity::new, ModBlocks.STEAM_ENGINE);
	public static final BlockEntityType<TankBlockEntity> TANK = register("tank", TankBlockEntity::new, ModBlocks.TANK);
	public static final BlockEntityType<PumpBlockEntity> PUMP = register("pump", PumpBlockEntity::new, ModBlocks.PUMP);

	private ModBlockEntities() {
	}

	public static void init() {
		FluidStorage.SIDED.registerForBlockEntity((tank, side) -> tank.column(), TANK);
		FluidStorage.SIDED.registerForBlockEntity(SteamEngineBlockEntity::fluidStorage, STEAM_ENGINE);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, BOILER_CASING);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, CRUCIBLE);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, CASTING_TABLE);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, STEAM_HAMMER);
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(blocks)));
	}
}
