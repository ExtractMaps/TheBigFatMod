package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.tool.DroneDockBlockEntity;
import com.extractmaps.bigfatmod.realm.RealmConsoleBlockEntity;
import com.extractmaps.bigfatmod.far.ConnectorBlockEntity;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.far.GateBlockEntity;
import com.extractmaps.bigfatmod.far.SpaceFolderBlockEntity;
import com.extractmaps.bigfatmod.far.ChunkAnchorBlockEntity;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.far.WormholeBlockEntity;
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
import com.extractmaps.bigfatmod.network.CableBlockEntity;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.LightPanelBlockEntity;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.network.StockDisplayBlockEntity;
import com.extractmaps.bigfatmod.network.TransferPortBlockEntity;
import com.extractmaps.bigfatmod.storage.CellWorkbenchBlockEntity;
import com.extractmaps.bigfatmod.storage.HullChestBlockEntity;
import com.extractmaps.bigfatmod.terminal.CellChestBlockEntity;
import com.extractmaps.bigfatmod.terminal.MachineTerminalBlockEntity;
import com.extractmaps.bigfatmod.terminal.TerminalBlockEntity;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.crafting.FabricatorBlockEntity;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
import com.extractmaps.bigfatmod.logistics.BreakerBlockEntity;
import com.extractmaps.bigfatmod.logistics.InterfaceBlockEntity;
import com.extractmaps.bigfatmod.logistics.LevelSensorBlockEntity;
import com.extractmaps.bigfatmod.logistics.MoverBlockEntity;
import com.extractmaps.bigfatmod.logistics.PlacerBlockEntity;
import com.extractmaps.bigfatmod.logistics.StorageLinkBlockEntity;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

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
	public static final BlockEntityType<TankBlockEntity> TANK = register("tank", TankBlockEntity::new, ModBlocks.TANK, ModBlocks.HULL_TANK);
	public static final BlockEntityType<PumpBlockEntity> PUMP = register("pump", PumpBlockEntity::new, ModBlocks.PUMP);

	public static final BlockEntityType<CableBlockEntity> CABLE = register(
		"cable",
		CableBlockEntity::new,
		Stream.concat(Stream.of(ModBlocks.NETWORK_CABLE, ModBlocks.SMART_CABLE, ModBlocks.DENSE_CABLE, ModBlocks.POWER_LINK, ModBlocks.SWITCH_CABLE), ModBlocks.COLORED_CABLES.values().stream())
			.toArray(Block[]::new)
	);
	public static final BlockEntityType<PowerInletBlockEntity> POWER_INLET = register("power_inlet", PowerInletBlockEntity::new, ModBlocks.POWER_INLET);
	public static final BlockEntityType<DriveBayBlockEntity> DRIVE_BAY = register("drive_bay", DriveBayBlockEntity::new, ModBlocks.DRIVE_BAY);
	public static final BlockEntityType<CellChestBlockEntity> CELL_CHEST = register("cell_chest", CellChestBlockEntity::new, ModBlocks.CELL_CHEST);
	public static final BlockEntityType<TransferPortBlockEntity> TRANSFER_PORT = register("transfer_port", TransferPortBlockEntity::new, ModBlocks.TRANSFER_PORT);
	public static final BlockEntityType<CellWorkbenchBlockEntity> CELL_WORKBENCH = register("cell_workbench", CellWorkbenchBlockEntity::new, ModBlocks.CELL_WORKBENCH);
	public static final BlockEntityType<TerminalBlockEntity> TERMINAL = register(
		"terminal", TerminalBlockEntity::new, ModBlocks.NEXUS_TERMINAL, ModBlocks.CRAFTING_TERMINAL, ModBlocks.BLUEPRINT_TERMINAL
	);
	public static final BlockEntityType<StockDisplayBlockEntity> STOCK_DISPLAY = register("stock_display", StockDisplayBlockEntity::new, ModBlocks.STOCK_DISPLAY);
	public static final BlockEntityType<LightPanelBlockEntity> LIGHT_PANEL = register("light_panel", LightPanelBlockEntity::new, ModBlocks.LIGHT_PANEL);
	public static final BlockEntityType<HullChestBlockEntity> HULL_CHEST = register("hull_chest", HullChestBlockEntity::new, ModBlocks.HULL_CHEST);

	public static final BlockEntityType<MoverBlockEntity> MOVER = register("mover", MoverBlockEntity::new, ModBlocks.IMPORTER, ModBlocks.EXPORTER);
	public static final BlockEntityType<StorageLinkBlockEntity> STORAGE_LINK = register("storage_link", StorageLinkBlockEntity::new, ModBlocks.STORAGE_LINK);
	public static final BlockEntityType<InterfaceBlockEntity> INTERFACE = register("interface", InterfaceBlockEntity::new, ModBlocks.INTERFACE, ModBlocks.INTERFACE_PANEL);
	public static final BlockEntityType<BreakerBlockEntity> BREAKER_PANEL = register("breaker_panel", BreakerBlockEntity::new, ModBlocks.BREAKER_PANEL);
	public static final BlockEntityType<PlacerBlockEntity> PLACER_PANEL = register("placer_panel", PlacerBlockEntity::new, ModBlocks.PLACER_PANEL);
	public static final BlockEntityType<LevelSensorBlockEntity> LEVEL_SENSOR = register("level_sensor", LevelSensorBlockEntity::new, ModBlocks.LEVEL_SENSOR);
	public static final BlockEntityType<DispatcherBlockEntity> DISPATCHER = register("dispatcher", DispatcherBlockEntity::new, ModBlocks.DISPATCHER);
	public static final BlockEntityType<FabricatorBlockEntity> FABRICATOR = register("fabricator", FabricatorBlockEntity::new, ModBlocks.FABRICATOR);
	public static final BlockEntityType<MainframeBlockEntity> MAINFRAME = register(
		"mainframe",
		MainframeBlockEntity::new,
		Stream.concat(Stream.of(ModBlocks.MAINFRAME_UNIT, ModBlocks.MAINFRAME_PROCESSOR, ModBlocks.MAINFRAME_MONITOR), ModBlocks.MAINFRAME_MEMORIES.values().stream())
			.toArray(Block[]::new)
	);
	public static final BlockEntityType<MachineTerminalBlockEntity> MACHINE_TERMINAL = register("machine_terminal", MachineTerminalBlockEntity::new, ModBlocks.MACHINE_TERMINAL);

	public static final BlockEntityType<WormholeBlockEntity> WORMHOLE_LINK = register("wormhole_link", WormholeBlockEntity::new, ModBlocks.WORMHOLE_LINK);
	public static final BlockEntityType<BeaconBlockEntity> WIRELESS_BEACON = register("wireless_beacon", BeaconBlockEntity::new, ModBlocks.WIRELESS_BEACON);
	public static final BlockEntityType<ChunkAnchorBlockEntity> CHUNK_ANCHOR = register("chunk_anchor", ChunkAnchorBlockEntity::new, ModBlocks.CHUNK_ANCHOR);
	public static final BlockEntityType<SpaceFolderBlockEntity> SPACE_PORT = register("space_port", SpaceFolderBlockEntity::new, ModBlocks.SPACE_PORT);
	public static final BlockEntityType<GateBlockEntity> QUANTUM_GATE = register("quantum_gate", GateBlockEntity::new, ModBlocks.QUANTUM_GATE);
	public static final BlockEntityType<StarforgeBlockEntity> STARFORGE = register("starforge", StarforgeBlockEntity::new, ModBlocks.STARFORGE);
	public static final BlockEntityType<ConnectorBlockEntity> QUANTUM_CONNECTOR = register("quantum_connector", ConnectorBlockEntity::new, ModBlocks.QUANTUM_CONNECTOR);
	public static final BlockEntityType<DroneDockBlockEntity> DRONE_DOCK = register("drone_dock", DroneDockBlockEntity::new, ModBlocks.DRONE_DOCK);
	public static final BlockEntityType<RealmConsoleBlockEntity> REALM_CONSOLE = register("realm_console", RealmConsoleBlockEntity::new, ModBlocks.REALM_CONSOLE);

	private ModBlockEntities() {
	}

	public static void init() {
		WormholeBlockEntity.registerStorages();
		ItemStorage.SIDED.registerForBlockEntity(InterfaceBlockEntity::items, INTERFACE);
		FluidStorage.SIDED.registerForBlockEntity(InterfaceBlockEntity::fluids, INTERFACE);
		ItemStorage.SIDED.registerForBlockEntity(DispatcherBlockEntity::items, DISPATCHER);
		FluidStorage.SIDED.registerForBlockEntity(DispatcherBlockEntity::fluids, DISPATCHER);
		FluidStorage.SIDED.registerForBlockEntity((tank, side) -> tank.column(), TANK);
		FluidStorage.SIDED.registerForBlockEntity((turbine, side) -> turbine.steam(), STEAM_TURBINE);
		EnergyStorage.SIDED.registerForBlockEntity((inlet, side) -> inlet.otherMods(), POWER_INLET);
		FluidStorage.SIDED.registerForBlockEntity(StationBlockEntity::fluidStorage, BOILER_CASING);
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(blocks)));
	}
}
