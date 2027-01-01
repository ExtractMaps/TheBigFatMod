package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.fluid.PipeBlock;
import com.extractmaps.bigfatmod.fluid.PumpBlock;
import com.extractmaps.bigfatmod.fluid.TankBlock;
import com.extractmaps.bigfatmod.fluid.ValveBlock;
import com.extractmaps.bigfatmod.machine.BatteryBlock;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.FuelGeneratorBlockEntity;
import com.extractmaps.bigfatmod.machine.MachineBlock;
import com.extractmaps.bigfatmod.machine.MachineBlockEntity;
import com.extractmaps.bigfatmod.machine.SteamTurbineBlockEntity;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlock;
import com.extractmaps.bigfatmod.steam.FireboxBlock;
import com.extractmaps.bigfatmod.tech.TapperBlock;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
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

	public static final Block FIREBOX = register("firebox", FireboxBlock::new, steel().lightLevel(state -> state.getValue(FireboxBlock.LIT) ? 13 : 0));
	public static final Block BOILER_CASING = register("boiler_casing", BoilerCasingBlock::new, steel());
	public static final Block FLUID_PIPE = register("fluid_pipe", PipeBlock::new, metal().strength(1.0F).noOcclusion());
	public static final Block VALVE = register("valve", ValveBlock::new, metal().strength(1.0F).noOcclusion());
	public static final Block PUMP = register("pump", PumpBlock::new, metal().strength(2.0F).noOcclusion());
	public static final Block TANK = register("tank", TankBlock::new, metal().strength(1.0F).noOcclusion());

	private ModBlocks() {
	}

	public static void init() {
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

	private static Block machine(String name, Device device, BiFunction<BlockPos, BlockState, DeviceBlockEntity> entity) {
		boolean glows = device != Device.CRUSHER && device != Device.PLATE_PRESS && device != Device.STEAM_TURBINE;
		return register(name, p -> new MachineBlock(device, entity, p), steel().lightLevel(state -> glows && state.getValue(MachineBlock.LIT) ? 11 : 0));
	}

	private static Block battery(String name, Device device) {
		return register(name, p -> new BatteryBlock(device, p), steel().lightLevel(state -> state.getValue(BatteryBlock.CHARGE)));
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, BigFatMod.id(name)), factory, properties);
	}
}
