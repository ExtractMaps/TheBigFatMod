package com.extractmaps.bigfatmod.registry;

import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import com.extractmaps.bigfatmod.building.TinyExplosiveBlock;
import com.extractmaps.bigfatmod.building.LightFixtureBlock;
import com.extractmaps.bigfatmod.tool.DroneDockBlock;
import com.extractmaps.bigfatmod.realm.RealmConsoleBlockEntity;
import com.extractmaps.bigfatmod.realm.ReturnPadBlock;
import com.extractmaps.bigfatmod.realm.RealmWallBlock;
import com.extractmaps.bigfatmod.far.FarMachineBlockEntity;
import com.extractmaps.bigfatmod.far.FarMachineBlock;
import com.extractmaps.bigfatmod.far.ConnectorBlockEntity;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.far.GateSurfaceBlock;
import com.extractmaps.bigfatmod.far.GateRingBlock;
import com.extractmaps.bigfatmod.far.SpaceFolderBlockEntity;
import com.extractmaps.bigfatmod.far.ChunkAnchorBlock;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.far.WormholeBlock;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.crafting.FabricatorBlockEntity;
import com.extractmaps.bigfatmod.crafting.MainframeBlock;
import com.extractmaps.bigfatmod.crystal.SeedBlock;
import com.extractmaps.bigfatmod.fluid.PipeBlock;
import com.extractmaps.bigfatmod.fluid.PumpBlock;
import com.extractmaps.bigfatmod.fluid.TankBlock;
import com.extractmaps.bigfatmod.fluid.ValveBlock;
import com.extractmaps.bigfatmod.logistics.ArmBlock;
import com.extractmaps.bigfatmod.logistics.BreakerBlockEntity;
import com.extractmaps.bigfatmod.logistics.InterfaceBlockEntity;
import com.extractmaps.bigfatmod.logistics.LevelSensorBlock;
import com.extractmaps.bigfatmod.logistics.MoverBlockEntity;
import com.extractmaps.bigfatmod.logistics.PlacerBlockEntity;
import com.extractmaps.bigfatmod.logistics.StorageLinkBlockEntity;
import com.extractmaps.bigfatmod.machine.BatteryBlock;
import com.extractmaps.bigfatmod.machine.CompactorBlockEntity;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.FuelGeneratorBlockEntity;
import com.extractmaps.bigfatmod.machine.SolarPanelBlock;
import com.extractmaps.bigfatmod.machine.ResonanceGeneratorBlockEntity;
import com.extractmaps.bigfatmod.machine.AcceleratorBlockEntity;
import com.extractmaps.bigfatmod.machine.LaserDrillBlockEntity;
import com.extractmaps.bigfatmod.machine.MachineBlock;
import com.extractmaps.bigfatmod.machine.MachineBlockEntity;
import com.extractmaps.bigfatmod.machine.SteamTurbineBlockEntity;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.LightPanelBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkBlock;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NexusCoreBlock;
import com.extractmaps.bigfatmod.network.PanelBlock;
import com.extractmaps.bigfatmod.network.PowerInletBlockEntity;
import com.extractmaps.bigfatmod.network.StockDisplayBlockEntity;
import com.extractmaps.bigfatmod.network.TransferPortBlockEntity;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlock;
import com.extractmaps.bigfatmod.steam.FireboxBlock;
import com.extractmaps.bigfatmod.storage.CellWorkbenchBlock;
import com.extractmaps.bigfatmod.storage.HullChestBlock;
import com.extractmaps.bigfatmod.tech.TapperBlock;
import com.extractmaps.bigfatmod.terminal.CellChestBlockEntity;
import com.extractmaps.bigfatmod.terminal.MachineTerminalBlockEntity;
import com.extractmaps.bigfatmod.terminal.TerminalBlockEntity;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

public final class ModBlocks {
	public static final Block TIN_ORE = register("tin_ore", Block::new, stone(MapColor.STONE).strength(3.0F, 3.0F));
	public static final Block DEEPSLATE_TIN_ORE = register(
		"deepslate_tin_ore", Block::new, stone(MapColor.DEEPSLATE).strength(4.5F, 3.0F).sound(BlockSoundSets.DEEPSLATE)
	);
	public static final Block TAPPER = register("tapper", TapperBlock::new, metal().strength(1.0F).noOcclusion());

	public static final Block BASIC_FRAME = register("basic_frame", Block::new, steel());
	/** Null when the world generation mod is there, which brings the same block. */
	public static final @Nullable Block HULL_PLATING = BigFatMod.HAS_WORLD_MOD ? null : register("hull_plating", Block::new, steel());
	public static final Block MACHINE_HULL = register("machine_hull", Block::new, steel());

	public static final Block FUEL_GENERATOR = machine("fuel_generator", Device.FUEL_GENERATOR, FuelGeneratorBlockEntity::new);
	public static final Block STEAM_TURBINE = machine("steam_turbine", Device.STEAM_TURBINE, SteamTurbineBlockEntity::new);
	public static final Block SMALL_BATTERY = battery("small_battery", Device.SMALL_BATTERY);
	public static final Block LARGE_BATTERY = battery("large_battery", Device.LARGE_BATTERY);
	public static final Block CREATIVE_BATTERY = battery("creative_battery", Device.CREATIVE_BATTERY);

	public static final Block CRUSHER = machine("crusher", Device.CRUSHER, MachineBlockEntity::new);
	public static final Block PLATE_PRESS = machine("plate_press", Device.PLATE_PRESS, MachineBlockEntity::new);
	public static final Block ALLOY_SMELTER = machine("alloy_smelter", Device.ALLOY_SMELTER, MachineBlockEntity::new);
	public static final Block ELECTRIC_FURNACE = machine("electric_furnace", Device.ELECTRIC_FURNACE, MachineBlockEntity::new);

	public static final Block CHARGER = machine("charger", Device.CHARGER, MachineBlockEntity::new);
	public static final Block ETCHER = machine("etcher", Device.ETCHER, MachineBlockEntity::new);
	public static final Block MATTER_COMPACTOR = machine("matter_compactor", Device.MATTER_COMPACTOR, CompactorBlockEntity::new);

	public static final Block SOLAR_PANEL = register("solar_panel", SolarPanelBlock::new, steel().noOcclusion());
	public static final Block RESONANCE_GENERATOR = machine("resonance_generator", Device.RESONANCE_GENERATOR, ResonanceGeneratorBlockEntity::new);
	public static final Block GROWTH_ACCELERATOR = machine("growth_accelerator", Device.GROWTH_ACCELERATOR, AcceleratorBlockEntity::new);
	public static final Block LASER_DRILL = machine("laser_drill", Device.LASER_DRILL, LaserDrillBlockEntity::new);

	public static final Block SMALL_NOVIUM_BUD = crystal("small_novium_bud", 3.0F, 8.0F, 2, BlockSoundSets.SMALL_AMETHYST_BUD);
	public static final Block MEDIUM_NOVIUM_BUD = crystal("medium_novium_bud", 4.0F, 10.0F, 4, BlockSoundSets.MEDIUM_AMETHYST_BUD);
	public static final Block LARGE_NOVIUM_BUD = crystal("large_novium_bud", 5.0F, 10.0F, 6, BlockSoundSets.LARGE_AMETHYST_BUD);
	public static final Block NOVIUM_CLUSTER = crystal("novium_cluster", 7.0F, 10.0F, 9, BlockSoundSets.AMETHYST_CLUSTER);
	/** What grows on a seed block, from small to full-grown. */
	public static final List<Block> CRYSTAL_STEPS = List.of(SMALL_NOVIUM_BUD, MEDIUM_NOVIUM_BUD, LARGE_NOVIUM_BUD, NOVIUM_CLUSTER);
	public static final Block SPENT_SEED_BLOCK = register("spent_seed_block", Block::new, seed(0));
	public static final Block WORN_SEED_BLOCK = register("worn_seed_block", p -> new SeedBlock(() -> SPENT_SEED_BLOCK, true, p), seed(3));
	public static final Block FINE_SEED_BLOCK = register("fine_seed_block", p -> new SeedBlock(() -> WORN_SEED_BLOCK, true, p), seed(5));
	public static final Block PERFECT_SEED_BLOCK = register("perfect_seed_block", p -> new SeedBlock(() -> ModBlocks.PERFECT_SEED_BLOCK, false, p), seed(7));
	public static final Block STEEL_BLOCK = register("steel_block", Block::new, steel().strength(5.0F, 6.0F).requiresCorrectToolForDrops());

	// What meteorites and wrecks are made of. All null when the world generation mod is there, which brings the same blocks.
	public static final @Nullable Block NOVIUM_ORE = unlessWorldMod("novium_ore", stone(MapColor.TERRACOTTA_PURPLE).strength(5.0F, 6.0F).lightLevel(state -> 6));
	public static final @Nullable Block METEOR_ROCK = unlessWorldMod("meteor_rock", stone(MapColor.TERRACOTTA_PURPLE).strength(3.0F, 6.0F));
	public static final @Nullable Block SCORCHED_HULL = unlessWorldMod("scorched_hull", steel().mapColor(MapColor.COLOR_GRAY));
	public static final @Nullable Block HULL_LIGHT = unlessWorldMod("hull_light", steel().lightLevel(state -> 13));
	public static final @Nullable Block ASH = unlessWorldMod("ash", BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.5F).sound(BlockSoundSets.SAND));

	public static final Block FIREBOX = register("firebox", FireboxBlock::new, steel().lightLevel(state -> state.getValue(FireboxBlock.LIT) ? 13 : 0));
	public static final Block BOILER_CASING = register("boiler_casing", BoilerCasingBlock::new, steel());
	public static final Block FLUID_PIPE = register("fluid_pipe", PipeBlock::new, metal().strength(1.0F).noOcclusion());
	public static final Block VALVE = register("valve", ValveBlock::new, metal().strength(1.0F).noOcclusion());
	public static final Block PUMP = register("pump", PumpBlock::new, metal().strength(2.0F).noOcclusion());
	public static final Block TANK = register("tank", p -> new TankBlock(8, p), metal().strength(1.0F).noOcclusion());

	public static final Block NETWORK_CABLE = register("network_cable", p -> new CableBlock(CableBlock.Kind.NETWORK, null, p), cable());
	public static final Map<DyeColor, Block> COLORED_CABLES = new EnumMap<>(DyeColor.class);

	static {
		for (DyeColor color : DyeColor.values()) {
			COLORED_CABLES.put(color, register(color.getName() + "_network_cable", p -> new CableBlock(CableBlock.Kind.NETWORK, color, p), cable()));
		}
	}

	public static final Block SMART_CABLE = register("smart_cable", p -> new CableBlock.WithLights(CableBlock.Kind.SMART, p), cable());
	public static final Block DENSE_CABLE = register("dense_cable", p -> new CableBlock.WithLights(CableBlock.Kind.DENSE, p), cable());
	public static final Block POWER_LINK = register("power_link", p -> new CableBlock(CableBlock.Kind.LINK, null, p), cable());
	public static final Block NEXUS_CORE = register("nexus_core", NexusCoreBlock::new, steel().lightLevel(state -> state.getValue(NexusCoreBlock.LIT) ? 9 : 0));
	public static final Block POWER_INLET = device("power_inlet", PowerInletBlockEntity::new, 0);
	public static final Block DRIVE_BAY = device("drive_bay", DriveBayBlockEntity::new, 0);
	public static final Block CELL_CHEST = device("cell_chest", CellChestBlockEntity::new, 4);
	public static final Block TRANSFER_PORT = device("transfer_port", TransferPortBlockEntity::new, 4);
	public static final Block CELL_WORKBENCH = register("cell_workbench", CellWorkbenchBlock::new, steel());
	public static final Block NEXUS_TERMINAL = panel("nexus_terminal", TerminalBlockEntity::new, 7);
	public static final Block CRAFTING_TERMINAL = panel("crafting_terminal", TerminalBlockEntity::new, 7);
	public static final Block STOCK_DISPLAY = panel("stock_display", StockDisplayBlockEntity::new, 7);
	public static final Block LIGHT_PANEL = panel("light_panel", LightPanelBlockEntity::new, 15);
	public static final Block HULL_CHEST = register("hull_chest", HullChestBlock::new, steel());
	public static final Block HULL_TANK = register("hull_tank", p -> new TankBlock(32, p), steel().noOcclusion());

	public static final Block SWITCH_CABLE = register("switch_cable", CableBlock.Switch::new, cable());
	public static final Block IMPORTER = arm("importer", MoverBlockEntity::new, 4, 16);
	public static final Block EXPORTER = arm("exporter", MoverBlockEntity::new, 4, 16);
	public static final Block STORAGE_LINK = arm("storage_link", StorageLinkBlockEntity::new, 2, 16);
	public static final Block INTERFACE = device("interface", InterfaceBlockEntity::new, 4);
	public static final Block INTERFACE_PANEL = arm("interface_panel", InterfaceBlockEntity::new, 0, 3);
	public static final Block BREAKER_PANEL = arm("breaker_panel", BreakerBlockEntity::new, 0, 3);
	public static final Block PLACER_PANEL = arm("placer_panel", PlacerBlockEntity::new, 0, 3);
	public static final Block LEVEL_SENSOR = register("level_sensor", LevelSensorBlock::new, steel().strength(1.0F).noOcclusion().lightLevel(state -> state.getValue(LevelSensorBlock.POWERED) ? 7 : 0));
	public static final Block DISPATCHER = device("dispatcher", DispatcherBlockEntity::new, 4);
	public static final Block FABRICATOR = register(
		"fabricator", p -> new NetworkBlock(FabricatorBlockEntity::new, p), steel().noOcclusion().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 7 : 0)
	);
	public static final Block MAINFRAME_UNIT = mainframe("mainframe_unit", 0, 0);
	/** By how many kilobytes they have. */
	public static final Map<Integer, Block> MAINFRAME_MEMORIES = new LinkedHashMap<>();

	static {
		for (int size : List.of(1, 4, 16, 64, 256)) {
			MAINFRAME_MEMORIES.put(size, mainframe("mainframe_memory_" + size + "k", size * 1024, 0));
		}
	}

	public static final Block MAINFRAME_PROCESSOR = mainframe("mainframe_processor", 0, 1);
	public static final Block MAINFRAME_MONITOR = mainframe("mainframe_monitor", 0, 0);
	public static final Block BLUEPRINT_TERMINAL = panel("blueprint_terminal", TerminalBlockEntity::new, 7);
	public static final Block MACHINE_TERMINAL = panel("machine_terminal", MachineTerminalBlockEntity::new, 7);

	public static final Block WORMHOLE_LINK = register(
		"wormhole_link", WormholeBlock::new, steel().strength(1.0F).noOcclusion().lightLevel(state -> Math.max(state.getValue(WormholeBlock.LIGHT), state.getValue(NetworkDevice.ONLINE) ? 5 : 0))
	);
	public static final Block WIRELESS_BEACON = register(
		"wireless_beacon", p -> new NetworkBlock(BeaconBlockEntity::new, p), steel().noOcclusion().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 7 : 0)
	);
	public static final Block CHUNK_ANCHOR = register("chunk_anchor", ChunkAnchorBlock::new, steel().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 7 : 0));
	public static final Block SPACE_PORT = device("space_port", SpaceFolderBlockEntity::new, 4);
	public static final Block SPACE_PYLON = register("space_pylon", Block::new, steel().lightLevel(state -> 5));
	public static final Block QUANTUM_GATE = register("quantum_gate", GateRingBlock::new, steel().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 7 : 0));
	public static final Block GATE_SURFACE = register(
		"gate_surface", GateSurfaceBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollision().strength(-1.0F, 6.0F).noLootTable().noOcclusion().lightLevel(state -> 11)
	);
	public static final Block STAR_RING = register("star_ring", Block::new, steel().strength(5.0F, 1200.0F));
	public static final Block STARFORGE = far("starforge", StarforgeBlockEntity::new, steel().strength(5.0F, 1200.0F), 11);
	public static final Block DRONE_DOCK = register("drone_dock", DroneDockBlock::new, steel().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 7 : 0));
	public static final Block QUANTUM_CONNECTOR = far("quantum_connector", ConnectorBlockEntity::new, steel(), 9);
	public static final Block REALM_WALL = register(
		"realm_wall", RealmWallBlock::new, unbreakable().lightLevel(state -> RealmWallBlock.LIGHTS[state.getValue(RealmWallBlock.LIGHT)])
	);
	public static final Block RETURN_PAD = register("return_pad", ReturnPadBlock::new, unbreakable().lightLevel(state -> 12));
	public static final Block REALM_CONSOLE = far("realm_console", RealmConsoleBlockEntity::new, unbreakable(), 0);

	private ModBlocks() {
	}

	public static void init() {
	}

	/** The materials with a set of building blocks. Null where the world generation mod brings the block. */
	public static final List<String> BUILDING_SETS = List.of("hull", "novium", "nexite");
	public static final @Nullable Block NOVIUM_BLOCK = unlessWorldMod("novium_block", steel().mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 6.0F).requiresCorrectToolForDrops());
	public static final Block NEXITE_BLOCK = register("nexite_block", Block::new, building("nexite").lightLevel(state -> 5));
	/** In the order of the creative tab, by name. */
	public static final Map<String, Block> BUILDING = new LinkedHashMap<>();

	static {
		for (String set : BUILDING_SETS) {
			Block bricks = building(set + "_bricks", set, Block::new);
			building(set + "_brick_stairs", set, p -> new StairBlock(bricks.defaultBlockState(), p));
			building(set + "_brick_slab", set, SlabBlock::new);
			building(set + "_brick_wall", set, WallBlock::new);
			building(set + "_pillar", set, RotatedPillarBlock::new);
		}
	}

	public static final Block CLEAR_GLASS = register("clear_glass", TransparentBlock::new, glass());
	public static final Block GLOWING_GLASS = register("glowing_glass", TransparentBlock::new, glass().lightLevel(state -> 15));
	public static final Block LIGHT_FIXTURE = register("light_fixture", p -> new LightFixtureBlock(false, p), fixture());
	public static final Block SENSOR_LIGHT = register("sensor_light", p -> new LightFixtureBlock(true, p), fixture());
	public static final Block TINY_EXPLOSIVE = register(
		"tiny_explosive", TinyExplosiveBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(0.0F).sound(BlockSoundSets.GRASS).noOcclusion().lightLevel(state -> state.getValue(TinyExplosiveBlock.LIT) ? 7 : 0)
	);

	private static Block building(String name, String set, Function<BlockBehaviour.Properties, Block> factory) {
		Block block = register(name, factory, building(set));
		BUILDING.put(name, block);
		return block;
	}

	private static BlockBehaviour.Properties building(String set) {
		return switch (set) {
			case "novium" -> steel().mapColor(MapColor.COLOR_PURPLE);
			case "nexite" -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 6.0F).sound(BlockSoundSets.AMETHYST_BLOCK);
			default -> steel();
		};
	}

	private static BlockBehaviour.Properties glass() {
		return BlockBehaviour.Properties.of()
			.instrument(NoteBlockInstrument.HAT)
			.strength(0.3F)
			.sound(BlockSoundSets.GLASS)
			.noOcclusion()
			.isValidSpawn((state, level, pos, type) -> false)
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false);
	}

	private static BlockBehaviour.Properties fixture() {
		return steel().strength(0.5F).noOcclusion().noCollision().lightLevel(state -> state.getValue(LightFixtureBlock.LIT) ? 15 : 0);
	}

	private static BlockBehaviour.Properties stone(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(BlockSoundSets.COPPER);
	}

	private static BlockBehaviour.Properties steel() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(BlockSoundSets.METAL);
	}

	private static BlockBehaviour.Properties cable() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.5F).sound(BlockSoundSets.METAL).noOcclusion().dynamicShape();
	}

	private static BlockBehaviour.Properties unbreakable() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1.0F, 3600000.0F).sound(BlockSoundSets.METAL).noLootTable().isValidSpawn((state, level, pos, type) -> false);
	}

	private static Block far(String name, BiFunction<BlockPos, BlockState, FarMachineBlockEntity> entity, BlockBehaviour.Properties properties, int light) {
		return register(name, p -> new FarMachineBlock(entity, p), properties.lightLevel(state -> state.getValue(FarMachineBlock.LIT) ? light : 0));
	}

	private static Block device(String name, BiFunction<BlockPos, BlockState, NetworkDevice> entity, int light) {
		return register(name, p -> new NetworkBlock(entity, p), steel().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? light : 0));
	}

	private static Block panel(String name, BiFunction<BlockPos, BlockState, NetworkDevice> entity, int light) {
		return register(
			name, p -> new PanelBlock(entity, p), steel().strength(1.0F).noOcclusion().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? light : 0)
		);
	}

	private static Block arm(String name, BiFunction<BlockPos, BlockState, NetworkDevice> entity, int inset, int length) {
		return register(
			name, p -> new ArmBlock(entity, inset, length, p), steel().strength(1.0F).noOcclusion().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 3 : 0)
		);
	}

	private static Block mainframe(String name, int memory, int processors) {
		return register(name, p -> new MainframeBlock(memory, processors, p), steel().lightLevel(state -> state.getValue(NetworkDevice.ONLINE) ? 6 : 0));
	}

	private static BlockBehaviour.Properties seed(int light) {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_LIGHT_BLUE)
			.strength(1.5F)
			.sound(BlockSoundSets.AMETHYST_BLOCK)
			.requiresCorrectToolForDrops()
			.lightLevel(state -> light);
	}

	private static Block crystal(String name, float height, float width, int light, ResourceKey<BlockSoundSet> sound) {
		return register(
			name,
			p -> new AmethystClusterBlock(height, width, p),
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_LIGHT_BLUE)
				.forceSolidOn()
				.noOcclusion()
				.sound(sound)
				.strength(1.5F)
				.lightLevel(state -> light)
				.pushReaction(PushReaction.POPPED)
		);
	}

	private static @Nullable Block unlessWorldMod(String name, BlockBehaviour.Properties properties) {
		return BigFatMod.HAS_WORLD_MOD ? null : register(name, Block::new, properties);
	}

	private static Block machine(String name, Device device, BiFunction<BlockPos, BlockState, DeviceBlockEntity> entity) {
		boolean glows = device != Device.CRUSHER && device != Device.PLATE_PRESS && device != Device.STEAM_TURBINE && device != Device.MATTER_COMPACTOR;
		return register(name, p -> new MachineBlock(device, entity, p), steel().lightLevel(state -> glows && state.getValue(MachineBlock.LIT) ? 11 : 0));
	}

	private static Block battery(String name, Device device) {
		return register(name, p -> new BatteryBlock(device, p), steel().lightLevel(state -> state.getValue(BatteryBlock.CHARGE)));
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, BigFatMod.id(name)), factory, properties);
	}
}
