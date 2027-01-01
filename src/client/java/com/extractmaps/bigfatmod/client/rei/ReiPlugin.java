package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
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

	@Override
	public void registerCategories(CategoryRegistry registry) {
		for (Machine machine : Machine.values()) {
			registry.add(new MachineCategory(machine));
			registry.addWorkstations(category(machine), EntryStacks.of(machine.block()));
		}
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		var recipes = Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes();
		for (Machine machine : Machine.values()) {
			recipes.getAllOfType(machine.recipes().type).forEach(holder -> registry.add(new MachineDisplay(machine, holder)));
		}
	}

	@Override
	public void registerScreens(ScreenRegistry registry) {
		registry.registerClickArea(
			ProcessingScreen.class,
			context -> context.getScreen().isOverArrow(context.getMousePosition().x, context.getMousePosition().y)
				? ClickArea.Result.success().category(category(context.getScreen().getMenu().machine()))
				: ClickArea.Result.fail()
		);
	}

	@Override
	public void registerTransferHandlers(TransferHandlerRegistry registry) {
		for (Machine machine : Machine.values()) {
			registry.register(new MachineTransfer(machine));
		}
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
}
