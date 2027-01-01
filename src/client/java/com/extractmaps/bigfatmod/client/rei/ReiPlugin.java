package com.extractmaps.bigfatmod.client.rei;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import com.extractmaps.bigfatmod.client.network.PanelScreen;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.DeviceScreen;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ClickArea;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.transfer.info.stack.SlotAccessor;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Adds our machines to Roughly Enough Items. Only that mod loads this class, so players do not need to have it. */
public class ReiPlugin implements REIClientPlugin {
	/** Smelting in a furnace, which Roughly Enough Items lists itself. */
	private static final CategoryIdentifier<?> SMELTING = CategoryIdentifier.of(Identifier.withDefaultNamespace("plugins/smelting"));

	private static final CategoryIdentifier<?> CRAFTING = CategoryIdentifier.of(Identifier.withDefaultNamespace("plugins/crafting"));

	static CategoryIdentifier<MachineDisplay> category(MachineRecipe.Kind kind) {
		return CategoryIdentifier.of(BigFatMod.id(kind.name()));
	}

	private static List<Device> withRecipes() {
		return Stream.of(Device.values()).filter(device -> device.recipes() != null).toList();
	}

	@Override
	public void registerCategories(CategoryRegistry registry) {
		for (Device machine : withRecipes()) {
			registry.add(new MachineCategory(machine.recipes(), new ItemStack(machine.block()), machine.block().getName()));
			registry.addWorkstations(category(machine.recipes()), EntryStacks.of(machine.block()));
		}

		registry.add(new MachineCategory(ModRecipes.WATER_MIXING, new ItemStack(Items.WATER_BUCKET), Component.translatable("gui.bigfatmod.water_mixing")));
		registry.addWorkstations(category(ModRecipes.WATER_MIXING), EntryStacks.of(Items.WATER_BUCKET));
		registry.addWorkstations(SMELTING, EntryStacks.of(Device.ELECTRIC_FURNACE.block()));
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		var recipes = Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes();
		Stream.concat(withRecipes().stream().map(Device::recipes), Stream.of(ModRecipes.WATER_MIXING))
			.forEach(kind -> recipes.getAllOfType(kind.type).forEach(holder -> registry.add(new MachineDisplay(kind, holder))));
	}

	@Override
	public void registerScreens(ScreenRegistry registry) {
		registry.registerClickArea(DeviceScreen.class, context -> {
			DeviceScreen screen = context.getScreen();
			Device device = screen.getMenu().device();
			if (!screen.isOverArrow(context.getMousePosition().x, context.getMousePosition().y)) {
				return ClickArea.Result.fail();
			} else if (device == Device.ELECTRIC_FURNACE) {
				return ClickArea.Result.success().category(SMELTING);
			}

			return device.recipes() == null ? ClickArea.Result.fail() : ClickArea.Result.success().category(category(device.recipes()));
		});
	}

	/** Keeps the item list off the buttons beside the panel. */
	@Override
	public void registerExclusionZones(ExclusionZones zones) {
		zones.register(DeviceScreen.class, screen -> List.of(new Rectangle(screen.left() - 24, screen.top() + 4, 24, screen.sideButtons() * 22 + 2)));
		// The list asks for the exact class of a screen and for those it extends.
		zones.register(PanelScreen.class, screen -> List.of(new Rectangle(screen.left() - 30, screen.top(), 30, screen.sideButtonsBottom() + 2)));
	}

	@Override
	public void registerTransferHandlers(TransferHandlerRegistry registry) {
		for (Device machine : withRecipes()) {
			registry.register(new MachineTransfer(machine, category(machine.recipes())));
		}

		registry.register(new MachineTransfer(Device.ELECTRIC_FURNACE, SMELTING));
		registry.register(new GridTransfer());
	}

	/** Lays out a crafting recipe in a crafting terminal. The server takes the items from the network and from the player. */
	private static class GridTransfer implements TransferHandler {
		@Override
		public Result handle(Context context) {
			if (!(context.getMenu() instanceof TerminalMenu menu) || !menu.hasGrid() || !CRAFTING.equals(context.getDisplay().getCategoryIdentifier())) {
				return Result.createNotApplicable();
			}

			Identifier recipe = context.getDisplay().getDisplayLocation().orElse(null);
			if (recipe == null) {
				return Result.createNotApplicable();
			} else if (context.isActuallyCrafting()) {
				ClientPlayNetworking.send(new TerminalMenu.FillGrid(menu.containerId, recipe));
			}

			return Result.createSuccessful().blocksFurtherHandling();
		}
	}

	/** Puts the items of a recipe into the machine whose screen is open. */
	private record MachineTransfer(Device machine, CategoryIdentifier<?> category) implements SimpleTransferHandler {
		@Override
		public ApplicabilityResult checkApplicable(Context context) {
			boolean applicable = context.getMenu() instanceof DeviceMenu menu
				&& menu.device() == this.machine
				&& this.category.equals(context.getDisplay().getCategoryIdentifier());
			return applicable ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
		}

		@Override
		public Iterable<SlotAccessor> getInputSlots(Context context) {
			return IntStream.range(0, this.machine.inputsPerLane()).mapToObj(i -> SlotAccessor.fromSlot(context.getMenu().getSlot(i))).toList();
		}

		@Override
		public Iterable<SlotAccessor> getInventorySlots(Context context) {
			return IntStream.range(0, 36).mapToObj(i -> SlotAccessor.fromPlayerInventory(context.getMinecraft().player, i)).toList();
		}
	}
}
