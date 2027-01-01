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
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.terminal.TerminalKind;
import dev.architectury.fluid.FluidStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.plugin.common.displays.crafting.CraftingDisplay;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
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
	private static final CategoryIdentifier<?> SMITHING = CategoryIdentifier.of(Identifier.withDefaultNamespace("plugins/smithing"));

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
		registry.registerDraggableStackVisitor(new GhostVisitor());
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

	private static Rectangle bounds(PanelScreen<?> screen, Slot slot) {
		return new Rectangle(screen.left() + slot.x, screen.top() + slot.y, 16, 16);
	}

	private static @Nullable TransferVariant<?> key(EntryStack<?> stack) {
		return switch (stack.getValue()) {
			case ItemStack item when !item.isEmpty() -> ItemVariant.of(item);
			case FluidStack fluid when !fluid.isEmpty() -> FluidVariant.of(fluid.getFluid());
			default -> null;
		};
	}

	/** Players can drag something from the item list into every slot that only shows things. */
	private static class GhostVisitor implements DraggableStackVisitor<PanelScreen<?>> {
		@Override
		public <R extends Screen> boolean isHandingScreen(R screen) {
			return screen instanceof PanelScreen<?> panel && panel.getMenu() instanceof Ghosts.Menu;
		}

		private static Stream<Slot> slots(PanelScreen<?> screen) {
			return screen.getMenu().slots.stream().filter(slot -> slot instanceof Ghosts.GhostSlot && slot.isActive());
		}

		@Override
		public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<PanelScreen<?>> context, DraggableStack stack) {
			return key(stack.getStack()) == null ? Stream.empty() : slots(context.getScreen()).map(slot -> BoundsProvider.ofRectangle(bounds(context.getScreen(), slot)));
		}

		@Override
		public DraggedAcceptorResult acceptDraggedStack(DraggingContext<PanelScreen<?>> context, DraggableStack stack) {
			PanelScreen<?> screen = context.getScreen();
			TransferVariant<?> key = key(stack.getStack());
			Slot over = slots(screen).filter(slot -> bounds(screen, slot).contains(context.getCurrentPosition())).findFirst().orElse(null);
			if (key == null || over == null) {
				return DraggedAcceptorResult.PASS;
			}

			ClientPlayNetworking.send(new Ghosts.SetGhost(screen.getMenu().containerId, over.index, Optional.of(key)));
			return DraggedAcceptorResult.CONSUMED;
		}
	}

	/** Lays out a recipe on a blueprint terminal. */
	private static class DeskTransfer implements TransferHandler {
		/** Of everything that fits, what the network has most of. */
		private static CellContents.@Nullable Entry pick(TerminalMenu menu, List<? extends EntryStack<?>> options) {
			CellContents.Entry best = null;
			long most = -2;
			for (EntryStack<?> option : options) {
				TransferVariant<?> key = key(option);
				if (key != null) {
					long stored = menu.shown().getOrDefault(key, menu.craftable().contains(key) ? 0L : -1L);
					if (stored > most) {
						most = stored;
						best = new CellContents.Entry(key, option.getValue() instanceof ItemStack item ? item.getCount() : ((FluidStack)option.getValue()).getAmount());
					}
				}
			}

			return best;
		}

		@Override
		public Result handle(Context context) {
			if (!(context.getMenu() instanceof TerminalMenu menu) || menu.kind() != TerminalKind.BLUEPRINT) {
				return Result.createNotApplicable();
			}

			Display display = context.getDisplay();
			CategoryIdentifier<?> category = display.getCategoryIdentifier();
			List<? extends List<? extends EntryStack<?>>> from;
			Blueprint.Kind kind;
			if (display instanceof CraftingDisplay crafting) {
				from = crafting.getOrganisedInputEntries(3, 3);
				kind = Blueprint.Kind.CRAFTING;
			} else if (SMITHING.equals(category)) {
				from = display.getInputEntries();
				kind = Blueprint.Kind.SMITHING;
			} else if (SMELTING.equals(category) || display instanceof MachineDisplay) {
				from = display.getInputEntries();
				kind = Blueprint.Kind.MACHINE;
			} else {
				return Result.createNotApplicable();
			}

			if (!context.isActuallyCrafting()) {
				return Result.createSuccessful().blocksFurtherHandling();
			}

			List<Blueprint.Input> inputs = new ArrayList<>();
			for (int i = 0; i < Math.min(from.size(), Blueprint.INPUTS); i++) {
				boolean kept = display instanceof MachineDisplay machine && machine.kept.get(i);
				CellContents.Entry entry = kept || from.get(i) == null ? null : pick(menu, from.get(i));
				if (entry != null) {
					inputs.add(new Blueprint.Input(i, entry));
				}
			}

			List<CellContents.Entry> results = kind != Blueprint.Kind.MACHINE ? List.of() : display.getOutputEntries().stream().map(options -> pick(menu, options)).filter(Objects::nonNull).limit(Blueprint.OUTPUTS).toList();
			ClientPlayNetworking.send(new TerminalMenu.FillDesk(menu.containerId, kind, inputs, results));
			return Result.createSuccessful().blocksFurtherHandling();
		}
	}

	/** Keeps the item list off the buttons beside the panel. */
	@Override
	public void registerExclusionZones(ExclusionZones zones) {
		zones.register(DeviceScreen.class, screen -> List.of(new Rectangle(screen.left() - 24, screen.top() + 4, 24, screen.sideButtons() * 22 + 2), new Rectangle(screen.right(), screen.top(), DeviceScreen.CARDS_WIDTH, screen.cardsBottom())));
		// The list asks for the exact class of a screen and for those it extends.
		zones.register(PanelScreen.class, screen -> List.of(new Rectangle(screen.left() - 30, screen.top(), 30, screen.sideButtonsBottom() + 2), new Rectangle(screen.right(), screen.top(), DeviceScreen.CARDS_WIDTH, screen.sideSlotsBottom())));
	}

	@Override
	public void registerTransferHandlers(TransferHandlerRegistry registry) {
		for (Device machine : withRecipes()) {
			registry.register(new MachineTransfer(machine, category(machine.recipes())));
		}

		registry.register(new MachineTransfer(Device.ELECTRIC_FURNACE, SMELTING));
		registry.register(new GridTransfer());
		registry.register(new DeskTransfer());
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
