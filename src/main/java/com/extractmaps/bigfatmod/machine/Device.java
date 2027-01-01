package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.power.Fuel;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.terminal.PortableCellItem;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;

/**
 * Every block that runs on power and has a screen.
 *
 * <p>A machine has one or more lanes, which work side by side. Each has its own input slots and one output slot. All input slots come first.
 */
public enum Device {
	FUEL_GENERATOR(PowerHolder.Role.MAKES, 1, 1, false, 20_000, 40),
	STEAM_TURBINE(PowerHolder.Role.MAKES, 0, 0, false, 20_000, 120),
	SMALL_BATTERY(PowerHolder.Role.STORES, 0, 0, false, 100_000, 400),
	LARGE_BATTERY(PowerHolder.Role.STORES, 0, 0, false, 2_000_000, 4_000),
	CREATIVE_BATTERY(PowerHolder.Role.STORES, 0, 0, false, 2_000_000, 1_000_000),
	CRUSHER(PowerHolder.Role.USES, 1, 1, true, 4_000, 20),
	PLATE_PRESS(PowerHolder.Role.USES, 1, 1, true, 4_000, 20),
	ALLOY_SMELTER(PowerHolder.Role.USES, 1, 2, true, 6_000, 30),
	ELECTRIC_FURNACE(PowerHolder.Role.USES, 4, 1, true, 8_000, 10),
	CHARGER(PowerHolder.Role.USES, 1, 2, true, 20_000, 50),
	ETCHER(PowerHolder.Role.USES, 1, 3, true, 8_000, 30),
	MATTER_COMPACTOR(PowerHolder.Role.USES, 1, 1, true, 8_000, 40),
	SOLAR_PANEL(PowerHolder.Role.MAKES, 0, 0, false, 4_000, 8),
	RESONANCE_GENERATOR(PowerHolder.Role.MAKES, 0, 0, false, 20_000, 10),
	GROWTH_ACCELERATOR(PowerHolder.Role.USES, 0, 0, false, 4_000, 10),
	/** Has no input, and nine slots for what it mines. */
	LASER_DRILL(PowerHolder.Role.USES, 9, 0, true, 40_000, 100);

	private final PowerHolder.Role role;
	private final int lanes;
	private final int inputsPerLane;
	private final boolean output;
	private final long capacity;
	private final long rate;

	Device(PowerHolder.Role role, int lanes, int inputsPerLane, boolean output, long capacity, long rate) {
		this.role = role;
		this.lanes = lanes;
		this.inputsPerLane = inputsPerLane;
		this.output = output;
		this.capacity = capacity;
		this.rate = rate;
	}

	public PowerHolder.Role role() {
		return this.role;
	}

	/** Whether there are slots for upgrade cards on its screen. */
	public boolean takesCards() {
		return this.role == PowerHolder.Role.USES && this.inputsPerLane > 0 && this != MATTER_COMPACTOR;
	}

	public int lanes() {
		return this.lanes;
	}

	public int inputsPerLane() {
		return this.inputsPerLane;
	}

	public int inputs() {
		return this.lanes * this.inputsPerLane;
	}

	public boolean hasOutput() {
		return this.output;
	}

	public int slots() {
		return this.inputs() + (this.output ? this.lanes : 0);
	}

	public long capacity() {
		return this.capacity;
	}

	/** Panels work as one group, and nothing tells which of them a signal would have to reach. */
	public boolean hasMode() {
		return this != SOLAR_PANEL;
	}

	/** NV a tick: what a generator makes, what each lane of a machine uses, or the most that goes into and out of a battery. */
	public long rate() {
		return this.rate;
	}

	/** The recipes of the machine, or null if it has none of its own. */
	public MachineRecipe.@Nullable Kind recipes() {
		return switch (this) {
			case CRUSHER -> ModRecipes.CRUSHING;
			case PLATE_PRESS -> ModRecipes.PRESSING;
			case ALLOY_SMELTER -> ModRecipes.ALLOYING;
			case CHARGER -> ModRecipes.CHARGING;
			case ETCHER -> ModRecipes.ETCHING;
			default -> null;
		};
	}

	/** Whether the item can go into an input slot. Works on the server and on the player's side. */
	public boolean accepts(Level level, ItemStack stack) {
		if (this == FUEL_GENERATOR) {
			return Fuel.isFuel(stack);
		} else if (this == ELECTRIC_FURNACE) {
			return level.recipeAccess().propertySet(RecipePropertySet.FURNACE_INPUT).test(stack);
		} else if (this == MATTER_COMPACTOR) {
			return CompactorBlockEntity.takes(stack);
		} else if (this == CHARGER && stack.getItem() instanceof PortableCellItem) {
			return PortableCellItem.power(stack) < PortableCellItem.POWER_CAPACITY;
		}

		MachineRecipe.Kind recipes = this.recipes();
		return recipes != null && recipes.uses(level, stack);
	}

	public Component statusText(DeviceStatus status, String made) {
		return this.role == PowerHolder.Role.MAKES && status == DeviceStatus.WORKING
			? Component.translatable("gui.bigfatmod.making", made)
			: Component.translatable("gui.bigfatmod.status." + status.name().toLowerCase(Locale.ROOT));
	}

	public static Component amountText(long stored, long capacity) {
		return Component.translatable("gui.bigfatmod.power_of", Power.shortNumber(stored), Power.shortNumber(capacity));
	}

	public Block block() {
		return switch (this) {
			case FUEL_GENERATOR -> ModBlocks.FUEL_GENERATOR;
			case STEAM_TURBINE -> ModBlocks.STEAM_TURBINE;
			case SMALL_BATTERY -> ModBlocks.SMALL_BATTERY;
			case LARGE_BATTERY -> ModBlocks.LARGE_BATTERY;
			case CREATIVE_BATTERY -> ModBlocks.CREATIVE_BATTERY;
			case CRUSHER -> ModBlocks.CRUSHER;
			case PLATE_PRESS -> ModBlocks.PLATE_PRESS;
			case ALLOY_SMELTER -> ModBlocks.ALLOY_SMELTER;
			case ELECTRIC_FURNACE -> ModBlocks.ELECTRIC_FURNACE;
			case CHARGER -> ModBlocks.CHARGER;
			case ETCHER -> ModBlocks.ETCHER;
			case MATTER_COMPACTOR -> ModBlocks.MATTER_COMPACTOR;
			case SOLAR_PANEL -> ModBlocks.SOLAR_PANEL;
			case RESONANCE_GENERATOR -> ModBlocks.RESONANCE_GENERATOR;
			case GROWTH_ACCELERATOR -> ModBlocks.GROWTH_ACCELERATOR;
			case LASER_DRILL -> ModBlocks.LASER_DRILL;
		};
	}

	public MenuType<DeviceMenu> menu() {
		return ModMenus.DEVICES.get(this);
	}

	public BlockEntityType<? extends DeviceBlockEntity> blockEntity() {
		return switch (this) {
			case FUEL_GENERATOR -> ModBlockEntities.FUEL_GENERATOR;
			case STEAM_TURBINE -> ModBlockEntities.STEAM_TURBINE;
			case SMALL_BATTERY, LARGE_BATTERY, CREATIVE_BATTERY -> ModBlockEntities.BATTERY;
			case CRUSHER, PLATE_PRESS, ALLOY_SMELTER, ELECTRIC_FURNACE, CHARGER, ETCHER -> ModBlockEntities.MACHINE;
			case MATTER_COMPACTOR -> ModBlockEntities.MATTER_COMPACTOR;
			case SOLAR_PANEL -> ModBlockEntities.SOLAR_PANEL;
			case RESONANCE_GENERATOR -> ModBlockEntities.RESONANCE_GENERATOR;
			case GROWTH_ACCELERATOR -> ModBlockEntities.GROWTH_ACCELERATOR;
			case LASER_DRILL -> ModBlockEntities.LASER_DRILL;
		};
	}
}
