package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.client.StationScreen;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import java.util.List;
import java.util.stream.IntStream;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ClickArea;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.transfer.info.stack.SlotAccessor;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;

/** Adds our machines to Roughly Enough Items. Only that mod loads this class, so players do not need to have it. */
public class ReiPlugin implements REIClientPlugin {
	static CategoryIdentifier<MachineDisplay> category(Machine machine) {
		return CategoryIdentifier.of(BigFatMod.id(machine.recipes().name()));
	}

	/** Only the crucible and the casting table have recipes of their own. */
	static CategoryIdentifier<StationDisplay> category(Station station) {
		return CategoryIdentifier.of(BigFatMod.id(station == Station.CRUCIBLE ? "melting" : "casting"));
	}

	@Override
	public void registerCategories(CategoryRegistry registry) {
		for (Machine machine : Machine.values()) {
			registry.add(new MachineCategory(machine));
			registry.addWorkstations(category(machine), EntryStacks.of(machine.block()));
		}

		registry.addWorkstations(category(Machine.PRESS), EntryStacks.of(ModBlocks.STEAM_HAMMER));
		for (Station station : List.of(Station.CRUCIBLE, Station.CASTING_TABLE)) {
			registry.add(new StationCategory(station));
			registry.addWorkstations(category(station), EntryStacks.of(station.block()));
		}
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		var recipes = Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes();
		for (Machine machine : Machine.values()) {
			recipes.getAllOfType(machine.recipes().type).forEach(holder -> registry.add(new MachineDisplay(machine, holder)));
		}

		recipes.getAllOfType(ModRecipes.MELTING).forEach(holder -> registry.add(StationDisplay.melting(holder)));
		recipes.getAllOfType(ModRecipes.CASTING).forEach(holder -> registry.add(StationDisplay.casting(holder)));
	}

	@Override
	public void registerScreens(ScreenRegistry registry) {
		registry.registerClickArea(
			ProcessingScreen.class,
			context -> context.getScreen().isOverArrow(context.getMousePosition().x, context.getMousePosition().y)
				? ClickArea.Result.success().category(category(context.getScreen().getMenu().machine()))
				: ClickArea.Result.fail()
		);
		registry.registerClickArea(StationScreen.class, context -> {
			StationScreen screen = context.getScreen();
			if (!screen.isOverArrow(context.getMousePosition().x, context.getMousePosition().y)) {
				return ClickArea.Result.fail();
			}

			return switch (screen.getMenu().station()) {
				case CRUCIBLE, CASTING_TABLE -> ClickArea.Result.success().category(category(screen.getMenu().station()));
				case STEAM_HAMMER -> ClickArea.Result.success().category(category(Machine.PRESS));
				case FIREBOX, BOILER -> ClickArea.Result.fail();
			};
		});
	}

	@Override
	public void registerTransferHandlers(TransferHandlerRegistry registry) {
		for (Machine machine : Machine.values()) {
			registry.register(new MachineTransfer(machine));
		}

		registry.register(new StationTransfer(Station.CRUCIBLE, category(Station.CRUCIBLE)));
		registry.register(new StationTransfer(Station.STEAM_HAMMER, category(Machine.PRESS)));
	}

	/** Puts the items of a recipe into the machine whose screen is open. */
	private record MachineTransfer(Machine machine) implements SimpleTransferHandler {
		@Override
		public ApplicabilityResult checkApplicable(Context context) {
			boolean applicable = context.getMenu() instanceof ProcessingMenu menu
				&& menu.machine() == this.machine
				&& category(this.machine).equals(context.getDisplay().getCategoryIdentifier());
			return applicable ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
		}

		@Override
		public Iterable<SlotAccessor> getInputSlots(Context context) {
			return IntStream.range(0, this.machine.inputs()).mapToObj(i -> SlotAccessor.fromSlot(context.getMenu().getSlot(i))).toList();
		}

		@Override
		public Iterable<SlotAccessor> getInventorySlots(Context context) {
			return IntStream.range(0, 36).mapToObj(i -> SlotAccessor.fromPlayerInventory(context.getMinecraft().player, i)).toList();
		}
	}

	/** The same for the stations that take items. */
	private record StationTransfer(Station station, CategoryIdentifier<?> category) implements SimpleTransferHandler {
		@Override
		public ApplicabilityResult checkApplicable(Context context) {
			boolean applicable = context.getMenu() instanceof StationMenu menu
				&& menu.station() == this.station
				&& this.category.equals(context.getDisplay().getCategoryIdentifier());
			return applicable ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
		}

		@Override
		public Iterable<SlotAccessor> getInputSlots(Context context) {
			return IntStream.range(0, this.station.inputs()).mapToObj(i -> SlotAccessor.fromSlot(context.getMenu().getSlot(i))).toList();
		}

		@Override
		public Iterable<SlotAccessor> getInventorySlots(Context context) {
			return IntStream.range(0, 36).mapToObj(i -> SlotAccessor.fromPlayerInventory(context.getMinecraft().player, i)).toList();
		}
	}
}
