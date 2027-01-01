package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.CellItem;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.storage.StockStorage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jspecify.annotations.Nullable;

/**
 * A list of everything that is stored, with the player's own slots below it.
 *
 * <p>The server sends the whole list once, and after that only what changed. Searching and sorting happen on the player's side.
 */
public class TerminalMenu extends AbstractContainerMenu {
	public static final int LIST_X = 8;
	public static final int LIST_Y = 18;
	public static final int COLUMNS = 9;
	/** Where the slot of a cell chest and the grid are, below the list. */
	private static final int GRID_X = 26;
	private static final int RESULT_X = 120;
	public static final int CELL_X = -22;
	public static final int CELL_Y = 6;
	private static final int GRID = 9;
	private static final int ENTRIES_PER_PACKET = 200;

	/** How many rows fit on the screen of this player. Set by the client. */
	public static ToIntFunction<TerminalKind> rowsOnScreen = kind -> 5;

	/** New amounts. Zero means that there is none left. */
	public record Update(int menu, boolean first, List<CellContents.Entry> entries) implements CustomPacketPayload {
		public static final Type<Update> TYPE = new Type<>(BigFatMod.id("stock_update"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Update::menu, ByteBufCodecs.BOOL, Update::first, CellContents.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Update::entries, Update::new
		);

		@Override
		public Type<Update> type() {
			return TYPE;
		}
	}

	public enum Action {
		/** Takes a stack, or stores everything the player holds. */
		LEFT,
		/** Takes half a stack, stores one item, or empties a bucket. */
		RIGHT,
		/** Takes a stack straight into the inventory. */
		SHIFT
	}

	/** A click on the list. The key is empty when nothing was under the mouse. */
	public record Click(int menu, Action action, Optional<TransferVariant<?>> key) implements CustomPacketPayload {
		public static final Type<Click> TYPE = new Type<>(BigFatMod.id("terminal_click"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Click> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Click::menu,
			ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), Click::action,
			ByteBufCodecs.optional(Keys.STREAM_CODEC), Click::key,
			Click::new
		);

		@Override
		public Type<Click> type() {
			return TYPE;
		}
	}

	/** Puts the ingredients of a recipe into the grid. */
	public record FillGrid(int menu, Identifier recipe) implements CustomPacketPayload {
		public static final Type<FillGrid> TYPE = new Type<>(BigFatMod.id("fill_grid"));
		public static final StreamCodec<RegistryFriendlyByteBuf, FillGrid> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, FillGrid::menu, Identifier.STREAM_CODEC, FillGrid::recipe, FillGrid::new
		);

		@Override
		public Type<FillGrid> type() {
			return TYPE;
		}
	}

	private final TerminalKind kind;
	private final Player player;
	private final @Nullable TerminalHost host;
	private final int rows;
	private final ContainerData data;
	/** A slot that must stay as it is, because the item in it is what is open. */
	private final int lockedSlot;

	private final @Nullable TransientCraftingContainer grid;
	private final ResultContainer result = new ResultContainer();
	private final int gridStart;
	private final int inventoryStart;
	private List<ItemStack> gridBefore = List.of();

	private @Nullable Stock stock;
	private final Consumer<TransferVariant<?>> watcher;
	private final Set<TransferVariant<?>> changed = new HashSet<>();
	private final Map<TransferVariant<?>, Long> sent = new HashMap<>();
	private boolean first = true;

	/** On the player's side: what the server said. */
	private final Map<TransferVariant<?>, Long> shown = new HashMap<>();
	private int revision;

	public TerminalMenu(TerminalKind kind, int containerId, Inventory inventory) {
		this(kind, containerId, inventory, null, new SimpleContainer(1), -1);
	}

	/** @param cell the slot of a cell chest. Others don't show it. */
	public TerminalMenu(TerminalKind kind, int containerId, Inventory inventory, @Nullable TerminalHost host, Container cell, int lockedSlot) {
		super(kind.menu(), containerId);
		this.kind = kind;
		this.player = inventory.player;
		this.host = host;
		this.lockedSlot = lockedSlot;
		this.rows = host == null ? rowsOnScreen.applyAsInt(kind) : 1;
		this.watcher = this.changed::add;
		int y = this.listBottom() + 4;
		if (kind == TerminalKind.CHEST) {
			this.addSlot(new Slot(cell, 0, CELL_X, CELL_Y, Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return stack.getItem() instanceof CellItem;
				}

				@Override
				public int getMaxStackSize() {
					return 1;
				}
			});
		}

		if (kind == TerminalKind.CRAFTING) {
			this.grid = new TransientCraftingContainer(this, 3, 3);
			this.addSlot(new ResultSlot(this.player, this.grid, this.result, 0, RESULT_X, y + 18) {
				@Override
				public void onTake(Player player, ItemStack carried) {
					List<ItemStack> before = TerminalMenu.this.copyGrid();
					super.onTake(player, carried);
					TerminalMenu.this.refill(before);
				}
			});
			for (int i = 0; i < GRID; i++) {
				this.addSlot(new Slot(this.grid, i, GRID_X + i % 3 * 18, y + i / 3 * 18, Slot.Section.INPUT));
			}
		} else {
			this.grid = null;
		}

		this.gridStart = this.slots.size() - (this.grid == null ? 0 : GRID);
		this.inventoryStart = this.slots.size();
		int inventoryY = this.listBottom() + kind.extraHeight() + 14;
		for (int i = 0; i < 36; i++) {
			int index = i < 27 ? i + 9 : i - 27;
			int slotY = i < 27 ? inventoryY + i / 9 * 18 : inventoryY + 58;
			this.addSlot(new Slot(inventory, index, 8 + i % 9 * 18, slotY, i < 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR) {
				@Override
				public boolean mayPickup(Player player) {
					return index != TerminalMenu.this.lockedSlot;
				}
			});
		}

		this.data = host == null ? new SimpleContainerData(2) : new ContainerData() {
			@Override
			public int get(int id) {
				return id == 0 ? host.state().ordinal() : host.charge();
			}

			@Override
			public void set(int id, int value) {
			}

			@Override
			public int getCount() {
				return 2;
			}
		};
		this.addDataSlots(this.data);
	}

	public TerminalKind kind() {
		return this.kind;
	}

	public int rows() {
		return this.rows;
	}

	public int listBottom() {
		return LIST_Y + this.rows * 18;
	}

	public int height() {
		return this.listBottom() + this.kind.extraHeight() + 14 + 82;
	}

	public NetworkState state() {
		return NetworkState.values()[Math.clamp(this.data.get(0), 0, NetworkState.values().length - 1)];
	}

	/** From 0 to 1000, or negative if it has no charge of its own. */
	public int charge() {
		return (short)this.data.get(1);
	}

	public Map<TransferVariant<?>, Long> shown() {
		return this.shown;
	}

	/** Goes up when the list changes. */
	public int revision() {
		return this.revision;
	}

	public void receive(Update update) {
		if (update.first) {
			this.shown.clear();
		}

		for (CellContents.Entry entry : update.entries) {
			if (entry.amount() == 0) {
				this.shown.remove(entry.key());
			} else {
				this.shown.put(entry.key(), entry.amount());
			}
		}

		this.revision++;
	}

	@Override
	public void broadcastChanges() {
		this.checkGrid();
		super.broadcastChanges();
		if (this.host == null || !(this.player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		this.findStock();
		List<CellContents.Entry> entries = new ArrayList<>();
		for (TransferVariant<?> key : this.changed) {
			long amount = this.stock == null ? 0 : this.stock.amount(key);
			if (this.sent.getOrDefault(key, 0L) != amount) {
				entries.add(new CellContents.Entry(key, amount));
				if (amount == 0) {
					this.sent.remove(key);
				} else {
					this.sent.put(key, amount);
				}
			}
		}

		this.changed.clear();
		if (this.first || !entries.isEmpty()) {
			for (int start = 0; start == 0 || start < entries.size(); start += ENTRIES_PER_PACKET) {
				List<CellContents.Entry> part = entries.subList(start, Math.min(entries.size(), start + ENTRIES_PER_PACKET));
				if (ServerPlayNetworking.canSend(serverPlayer, Update.TYPE)) {
					ServerPlayNetworking.send(serverPlayer, new Update(this.containerId, this.first, List.copyOf(part)));
				}

				this.first = false;
			}
		}
	}

	/** The network makes a new one whenever a cell was moved. Then everything that differs has to be sent. */
	private @Nullable Stock findStock() {
		Stock now = this.host == null ? null : this.host.stock();
		if (now != this.stock) {
			if (this.stock != null) {
				this.stock.unwatch(this.watcher);
			}

			this.stock = now;
			this.changed.addAll(this.sent.keySet());
			if (now != null) {
				now.watch(this.watcher);
				this.changed.addAll(now.amounts().keySet());
			}
		}

		return now;
	}

	public void handle(Click click) {
		Stock stock = this.findStock();
		if (stock == null || !this.stillValid(this.player)) {
			return;
		}

		ItemStack carried = this.getCarried();
		TransferVariant<?> key = click.key.orElse(null);
		if (!carried.isEmpty() && click.action != Action.SHIFT) {
			if (key instanceof FluidVariant fluid && !fluid.isBlank() && this.fillCarried(stock, fluid) || click.action == Action.RIGHT && this.emptyCarried(stock)) {
				return;
			}

			int count = click.action == Action.LEFT ? carried.getCount() : 1;
			carried.shrink(this.store(stock, carried, count));
			this.setCarried(carried);
		} else if (key instanceof ItemVariant item && !item.isBlank()) {
			long size = Math.min(stock.amount(key), item.toStack().getMaxStackSize());
			ItemStack taken = this.takeOut(stock, item, click.action == Action.RIGHT ? Math.ceilDiv(size, 2) : size);
			if (click.action != Action.SHIFT) {
				this.setCarried(taken);
			} else if (!taken.isEmpty()) {
				this.moveItemStackTo(taken, this.inventoryStart, this.inventoryStart + 36, true);
				// What did not fit goes back.
				taken.shrink(this.store(stock, taken, taken.getCount()));
				this.player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
			}
		}
	}

	private int store(Stock stock, ItemStack stack, int count) {
		if (stack.isEmpty() || !this.pay()) {
			return 0;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			long moved = stock.insert(ItemVariant.of(stack), count, transaction);
			transaction.commit();
			return (int)moved;
		}
	}

	private ItemStack takeOut(Stock stock, ItemVariant item, long count) {
		if (count <= 0 || !this.pay()) {
			return ItemStack.EMPTY;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			int moved = (int)stock.extract(item, count, transaction);
			transaction.commit();
			return moved == 0 ? ItemStack.EMPTY : item.toStack(moved);
		}
	}

	private boolean pay() {
		return this.host != null && this.host.pay();
	}

	private boolean fillCarried(Stock stock, FluidVariant fluid) {
		var container = FluidStorage.ITEM.find(this.getCarried(), ContainerItemContext.ofPlayerCursor(this.player, this));
		return container != null
			&& this.pay()
			&& StorageUtil.move(StockStorage.fluids(stock), container, fluid::equals, FluidConstants.BUCKET, null) > 0;
	}

	private boolean emptyCarried(Stock stock) {
		var container = FluidStorage.ITEM.find(this.getCarried(), ContainerItemContext.ofPlayerCursor(this.player, this));
		return container != null
			&& StorageUtil.findStoredResource(container) != null
			&& this.pay()
			&& StorageUtil.move(container, StockStorage.fluids(stock), fluid -> true, FluidConstants.BUCKET, null) > 0;
	}

	// The crafting grid.

	private List<ItemStack> copyGrid() {
		return this.grid == null ? List.of() : this.grid.getItems().stream().map(ItemStack::copy).toList();
	}

	/** Puts one of each used-up ingredient back into the grid. */
	private void refill(List<ItemStack> before) {
		Stock stock = this.player.level().isClientSide() ? null : this.findStock();
		if (stock == null) {
			return;
		}

		for (int i = 0; i < before.size(); i++) {
			if (!before.get(i).isEmpty() && this.grid.getItem(i).isEmpty()) {
				this.grid.setItem(i, this.takeOut(stock, ItemVariant.of(before.get(i)), 1));
			}
		}
	}

	/** Looks up the recipe again if anything in the grid changed. */
	private void checkGrid() {
		if (this.grid == null || !(this.player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		List<ItemStack> now = this.grid.getItems();
		if (this.gridBefore.size() == now.size() && ItemStack.listMatches(this.gridBefore, now)) {
			return;
		}

		this.gridBefore = this.copyGrid();
		CraftingInput input = this.grid.asCraftInput();
		ServerLevel level = serverPlayer.level();
		Optional<RecipeHolder<CraftingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		ItemStack made = recipe.filter(holder -> this.result.setRecipeUsed(serverPlayer, holder)).map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
		this.result.setItem(0, made.isItemEnabled(level.enabledFeatures()) ? made : ItemStack.EMPTY);
	}

	@Override
	public void slotsChanged(Container container) {
		super.slotsChanged(container);
		this.checkGrid();
	}

	/** Takes what the recipe needs out of the network, and otherwise out of the player's inventory. */
	public boolean hasGrid() {
		return this.grid != null;
	}

	public void handle(FillGrid fill) {
		if (this.grid == null || !(this.player.level() instanceof ServerLevel level) || !this.stillValid(this.player)) {
			return;
		}

		Object recipe = level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, fill.recipe)).map(RecipeHolder::value).orElse(null);
		if (!(recipe instanceof CraftingRecipe crafting)) {
			return;
		}

		this.emptyGrid();
		List<Ingredient> ingredients = crafting.placementInfo().ingredients();
		List<Integer> places = crafting.placementInfo().slotsToIngredientIndex();
		int width = crafting instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
		for (int i = 0; i < places.size(); i++) {
			int slot = i / width * 3 + i % width;
			if (places.get(i) >= 0 && slot < GRID) {
				this.grid.setItem(slot, this.findIngredient(ingredients.get(places.get(i))));
			}
		}
	}

	private ItemStack findIngredient(Ingredient ingredient) {
		Stock stock = this.findStock();
		if (stock != null) {
			for (TransferVariant<?> key : List.copyOf(stock.amounts().keySet())) {
				if (key instanceof ItemVariant item && ingredient.test(item.toStack())) {
					ItemStack taken = this.takeOut(stock, item, 1);
					if (!taken.isEmpty()) {
						return taken;
					}
				}
			}
		}

		for (int i = this.inventoryStart; i < this.slots.size(); i++) {
			Slot slot = this.slots.get(i);
			if (slot.mayPickup(this.player) && ingredient.test(slot.getItem())) {
				return slot.remove(1);
			}
		}

		return ItemStack.EMPTY;
	}

	/** Back into the network, or into the inventory where that is full. */
	private void emptyGrid() {
		Stock stock = this.findStock();
		for (int i = 0; i < GRID; i++) {
			ItemStack stack = this.grid.removeItemNoUpdate(i);
			if (stock != null) {
				stack.shrink(this.store(stock, stack, stack.getCount()));
			}

			if (!stack.isEmpty()) {
				this.player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
			}
		}

		this.checkGrid();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.grid != null && this.host != null) {
			this.emptyGrid();
			return true;
		}

		return false;
	}

	// Slots.

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		this.checkGrid();
		// Number keys can move the open item without clicking on it.
		if (input != ContainerInput.SWAP || button != this.lockedSlot) {
			super.clicked(slotIndex, button, input, player);
		}
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target.container != this.result && super.canTakeItemForPickAll(carried, target);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		// The server knows what is stored, so it does all of this.
		if (this.host == null) {
			return ItemStack.EMPTY;
		}

		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		} else if (slot.container == this.result) {
			this.craftStack(slot);
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		if (this.kind == TerminalKind.CHEST && slotIndex == 0) {
			this.moveItemStackTo(stack, this.inventoryStart, this.slots.size(), true);
		} else {
			if (this.kind == TerminalKind.CHEST && stack.getItem() instanceof CellItem && !this.slots.getFirst().hasItem()) {
				this.moveItemStackTo(stack, 0, 1, false);
			}

			Stock stock = this.findStock();
			if (stock != null) {
				stack.shrink(this.store(stock, stack, stack.getCount()));
			}

			if (slotIndex < this.inventoryStart && !stack.isEmpty()) {
				this.moveItemStackTo(stack, this.inventoryStart, this.slots.size(), true);
			}
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return ItemStack.EMPTY;
	}

	/** Crafts until there is a full stack, or nothing left to make it of. */
	private void craftStack(Slot slot) {
		ItemStack wanted = slot.getItem().copy();
		int made = 0;
		while (ItemStack.isSameItemSameComponents(slot.getItem(), wanted)
			&& (made == 0 || made + wanted.getCount() <= wanted.getMaxStackSize())
			&& (this.player.getInventory().getFreeSlot() >= 0 || this.player.getInventory().getSlotWithRemainingSpace(wanted) >= 0)) {
			ItemStack out = slot.remove(wanted.getCount());
			made += out.getCount();
			slot.onTake(this.player, out);
			this.player.getInventory().placeItemBackInInventory(out, Prediction.SERVER_ONLY);
			this.checkGrid();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return this.host == null || this.host.stillValid(player);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (this.host != null) {
			if (this.grid != null) {
				this.emptyGrid();
			}

			if (this.stock != null) {
				this.stock.unwatch(this.watcher);
			}
		}
	}
}
