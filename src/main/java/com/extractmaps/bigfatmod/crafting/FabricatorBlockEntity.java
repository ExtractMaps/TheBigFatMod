package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardSlots;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Crafts what a dispatcher asks for. With a blueprint of its own it crafts whatever is put into its grid. */
public class FabricatorBlockEntity extends NetworkDevice implements MenuProvider, WorldlyContainer {
	public static final int OUTPUT = 9;
	public static final int BLUEPRINT = 10;
	public static final int SLOTS = 11;
	public static final int CARDS = 5;
	static final Map<Card, Integer> TAKES = Map.of(Card.SPEED, 5, Card.POWER, 2);
	/** Ticks for one craft. */
	private static final int TIME = 20;
	private static final int[] STEPS = {1, 2, 4, 7, 10, 20};
	private static final int POWER_PER_STEP = 5;
	private static final int[] ALL = IntStream.range(0, BLUEPRINT).toArray();

	private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	final CardSlots cards = new CardSlots(CARDS, TAKES, this::setChanged);
	/** What a dispatcher asked for. */
	private @Nullable Blueprint order;
	private int progress;
	/** What did not fit into the output slot, such as empty buckets. */
	private final List<ItemStack> waiting = new ArrayList<>();
	/** What the hologram shows. */
	private ItemVariant shown = ItemVariant.blank();

	public FabricatorBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FABRICATOR, pos, state);
	}

	@Override
	public int powerUse() {
		return 1;
	}

	@Override
	public boolean usesChannel() {
		return false;
	}

	/** Takes the ingredients for one round, if it has nothing else to do. */
	boolean accept(Blueprint blueprint) {
		if (!this.isOnline() || this.order != null || this.ownBlueprint() != null || !this.waiting.isEmpty() || this.items.stream().anyMatch(stack -> !stack.isEmpty())) {
			return false;
		}

		this.order = blueprint;
		NonNullList<ItemStack> grid = blueprint.grid();
		for (int i = 0; i < grid.size(); i++) {
			this.items.set(i, grid.get(i));
		}

		this.progress = 0;
		this.setChangedQuietly();
		return true;
	}

	private @Nullable Blueprint ownBlueprint() {
		Blueprint blueprint = BlueprintItem.read(this.items.get(BLUEPRINT));
		return blueprint == null || blueprint.kind() == Blueprint.Kind.MACHINE ? null : blueprint;
	}

	private @Nullable Blueprint blueprint() {
		return this.order != null ? this.order : this.ownBlueprint();
	}

	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		this.sendBack(network);
		Blueprint blueprint = this.blueprint();
		if (blueprint == null || !this.waiting.isEmpty() || !this.items.get(OUTPUT).isEmpty() || !this.isGridFull(blueprint)) {
			return;
		}

		int steps = STEPS[this.cards.count(Card.SPEED)];
		if (!network.usePower(Math.ceilDiv(POWER_PER_STEP * steps * (4 - this.cards.count(Card.POWER)), 4))) {
			return;
		}

		this.show(blueprint);
		this.progress += steps;
		if (this.progress >= TIME) {
			this.progress = 0;
			List<ItemStack> made = Blueprint.craft(level, blueprint.kind(), this.items.subList(0, OUTPUT), 0);
			if (blueprint.kind() == Blueprint.Kind.STONECUTTING) {
				// Several things can be cut from the same block, and the blueprint knows which one it is.
				made = List.of(((ItemVariant)blueprint.main().key()).toStack((int)blueprint.main().amount()));
			}

			for (int i = 0; i < OUTPUT; i++) {
				this.items.get(i).shrink(1);
			}

			made.forEach(stack -> this.waiting.add(stack.copy()));
			this.sendBack(network);
		}

		this.setChangedQuietly();
	}

	private boolean isGridFull(Blueprint blueprint) {
		NonNullList<ItemStack> grid = blueprint.grid();
		return IntStream.range(0, OUTPUT).allMatch(i -> ItemStack.isSameItemSameComponents(grid.get(i), this.items.get(i)));
	}

	/** Into the network for a dispatcher, and otherwise into its own slot. */
	private void sendBack(Network network) {
		if (this.waiting.isEmpty()) {
			return;
		}

		if (this.order == null) {
			if (this.items.get(OUTPUT).isEmpty()) {
				this.items.set(OUTPUT, this.waiting.removeFirst());
				this.setChangedQuietly();
			}

			return;
		}

		for (ItemStack stack : this.waiting) {
			try (Transaction transaction = Transaction.openOuter()) {
				stack.shrink((int)network.stock().insert(ItemVariant.of(stack), stack.getCount(), transaction));
				transaction.commit();
			}
		}

		this.waiting.removeIf(ItemStack::isEmpty);
		if (this.waiting.isEmpty()) {
			this.order = null;
		}

		this.setChangedQuietly();
	}

	private void show(Blueprint blueprint) {
		if (blueprint.main().key() instanceof ItemVariant item && !item.equals(this.shown)) {
			this.shown = item;
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** The hologram goes out when there has been nothing to do for a moment. */
	@Override
	protected void slowTick(ServerLevel level) {
		if (this.blueprint() == null && this.progress == 0 && !this.shown.isBlank()) {
			this.shown = ItemVariant.blank();
			level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	public ItemVariant shown() {
		return this.shown;
	}

	/** The quality of life mod finds this by name. */
	public float progress() {
		return this.progress == 0 ? -1.0F : (float)this.progress / TIME;
	}

	int percent() {
		return this.progress * 100 / TIME;
	}

	// Slots.

	@Override
	public int[] getSlotsForFace(Direction side) {
		return ALL;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUTPUT;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot == BLUEPRINT) {
			Blueprint blueprint = BlueprintItem.read(stack);
			return blueprint != null && blueprint.kind() != Blueprint.Kind.MACHINE;
		}

		Blueprint own = this.order != null || slot == OUTPUT ? null : this.ownBlueprint();
		return own != null && ItemStack.isSameItemSameComponents(own.grid().get(slot), stack);
	}

	@Override
	public int getMaxStackSize() {
		// One of each, so that ingredients spread over the whole grid.
		return 1;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	public boolean isEmpty() {
		return this.items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
		this.setChanged();
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.items.set(slot, stack);
		this.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		this.items.clear();
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new FabricatorMenu(containerId, inventory, this, this.cards, this);
	}

	/** The items of an order belong to a job that still waits for the result, so they are dropped like all others. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this);
			Containers.dropContents(this.level, pos, this.cards);
			this.waiting.forEach(stack -> Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack));
			this.waiting.clear();
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
		this.cards.load(input);
		this.order = input.read("order", Blueprint.CODEC).orElse(null);
		this.progress = input.getIntOr("progress", 0);
		this.shown = input.read("shown", ItemVariant.CODEC).orElse(ItemVariant.blank());
		this.waiting.clear();
		input.listOrEmpty("waiting", ItemStack.CODEC).forEach(this.waiting::add);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		this.cards.write(output);
		output.storeNullable("order", Blueprint.CODEC, this.order);
		output.putInt("progress", this.progress);
		if (!this.shown.isBlank()) {
			output.store("shown", ItemVariant.CODEC, this.shown);
		}

		var list = output.list("waiting", ItemStack.CODEC);
		this.waiting.stream().filter(stack -> !stack.isEmpty()).forEach(list::add);
	}
}
