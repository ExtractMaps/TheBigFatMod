package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.fluid.PumpBlockEntity;
import com.extractmaps.bigfatmod.fluid.TankBlockEntity;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlockEntity;
import com.extractmaps.bigfatmod.steam.FireboxBlockEntity;
import com.extractmaps.bigfatmod.steam.StationBlockEntity;
import com.extractmaps.bigfatmod.tech.TapperBlockEntity;
import com.extractmaps.bigfatmod.machine.BatteryBlockEntity;
import com.extractmaps.bigfatmod.machine.CompactorBlockEntity;
import com.extractmaps.bigfatmod.machine.FuelGeneratorBlockEntity;
import com.extractmaps.bigfatmod.machine.SolarPanelBlockEntity;
import com.extractmaps.bigfatmod.machine.ResonanceGeneratorBlockEntity;
import com.extractmaps.bigfatmod.machine.AcceleratorBlockEntity;
import com.extractmaps.bigfatmod.machine.LaserDrillBlockEntity;
import com.extractmaps.bigfatmod.machine.MachineBlockEntity;
import com.extractmaps.bigfatmod.machine.SteamTurbineBlockEntity;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<FuelGeneratorBlockEntity> FUEL_GENERATOR = register("fuel_generator", FuelGeneratorBlockEntity::new, ModBlocks.FUEL_GENERATOR);
	public static final BlockEntityType<SteamTurbineBlockEntity> STEAM_TURBINE = register("steam_turbine", SteamTurbineBlockEntity::new, ModBlocks.STEAM_TURBINE);
	public static final BlockEntityType<BatteryBlockEntity> BATTERY = register(
		"battery", BatteryBlockEntity::new, ModBlocks.SMALL_BATTERY, ModBlocks.LARGE_BATTERY, ModBlocks.CREATIVE_BATTERY
	);
	public static final BlockEntityType<MachineBlockEntity> MACHINE = register(
		"machine", MachineBlockEntity::new, ModBlocks.CRUSHER, ModBlocks.PLATE_PRESS, ModBlocks.ALLOY_SMELTER, ModBlocks.ELECTRIC_FURNACE, ModBlocks.CHARGER, ModBlocks.ETCHER
	);
	public static final BlockEntityType<CompactorBlockEntity> MATTER_COMPACTOR = register("matter_compactor", CompactorBlockEntity::new, ModBlocks.MATTER_COMPACTOR);
	public static final BlockEntityType<SolarPanelBlockEntity> SOLAR_PANEL = register("solar_panel", SolarPanelBlockEntity::new, ModBlocks.SOLAR_PANEL);
	public static final BlockEntityType<ResonanceGeneratorBlockEntity> RESONANCE_GENERATOR = register(
		"resonance_generator", ResonanceGeneratorBlockEntity::new, ModBlocks.RESONANCE_GENERATOR
	);
	public static final BlockEntityType<AcceleratorBlockEntity> GROWTH_ACCELERATOR = register("growth_accelerator", AcceleratorBlockEntity::new, ModBlocks.GROWTH_ACCELERATOR);
	public static final BlockEntityType<LaserDrillBlockEntity> LASER_DRILL = register("laser_drill", LaserDrillBlockEntity::new, ModBlocks.LASER_DRILL);
	public static final BlockEntityType<TapperBlockEntity> TAPPER = register("tapper", TapperBlockEntity::new, ModBlocks.TAPPER);
	public static final BlockEntityType<FireboxBlockEntity> FIREBOX = register("firebox", FireboxBlockEntity::new, ModBlocks.FIREBOX);
	public static final BlockEntityType<BoilerCasingBlockEntity> BOILER_CASING = register("boiler_casing", BoilerCasingBlockEntity::new, ModBlocks.BOILER_CASING);
	public static final BlockEntityType<TankBlockEntity> TANK = register("tank", TankBlockEntity::new, ModBlocks.TANK);
	public static final BlockEntityType<PumpBlockEntity> PUMP = register("pump", PumpBlockEntity::new, ModBlocks.PUMP);

	private ModBlockEntities() {
	}

	public static void init() {
		FluidStorage.SIDED.registerForBlockEntity((tank, side) -> tank.column(), TANK);
		FluidStorage.SIDED.registerForBlockEntity((turbine, side) -> turbine.steam(), STEAM_TURBINE);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, BOILER_CASING);
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(blocks)));
	}
}
