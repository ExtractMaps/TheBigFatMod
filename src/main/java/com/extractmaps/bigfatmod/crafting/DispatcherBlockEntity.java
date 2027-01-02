package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.card.Configurable;
import com.extractmaps.bigfatmod.logistics.LogisticsBlockEntity;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.storage.StockStorage;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds blueprints, and gives the ingredients to the machines that touch it. It also takes back what they made. */
public class DispatcherBlockEntity extends NetworkDevice implements MenuProvider, Configurable {
	public static final int SLOTS = 9;
	private static final int POWER_USE = 3;

	/** When a machine gets the next round. */
	public enum Waits {
		/** Once it has used up the ingredients. */
		FOR_ROOM,
		/** Once its results are gone too. */
		UNTIL_DONE,
		/** At once, as long as everything fits. */
		NEVER
	}

	private final SimpleContainer blueprints = new SimpleContainer(SLOTS) {
		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return BlueprintItem.read(stack) != null;
		}

		@Override
		public void setChanged() {
			super.setChanged();
			DispatcherBlockEntity.this.blueprintsChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return Container.stillValidBlockEntity(DispatcherBlockEntity.this, player);
		}
	};
	private final Stock input = new Input();
	private final Storage<ItemVariant> items = StockStorage.items(this.input);
	private final Storage<FluidVariant> fluids = StockStorage.fluids(this.input);
	private Waits waits = Waits.FOR_ROOM;
	private int priority;
	private int nextSide;

	public DispatcherBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DISPATCHER, pos, state);
	}

	public SimpleContainer inventory() {
		return this.blueprints;
	}

	public List<Blueprint> blueprints() {
		return this.blueprints.getItems().stream().map(BlueprintItem::read).filter(Objects::nonNull).toList();
	}

	public Waits waits() {
		return this.waits;
	}

	void nextWaits() {
		this.waits = Waits.values()[(this.waits.ordinal() + 1) % Waits.values().length];
		this.setChanged();
	}

	public int priority() {
		return this.priority;
	}

	void setPriority(long priority) {
		this.priority = (int)Math.clamp(priority, -LogisticsBlockEntity.MAX_PRIORITY, LogisticsBlockEntity.MAX_PRIORITY);
		this.blueprintsChanged();
	}

	private void blueprintsChanged() {
		this.setChanged();
		Network network = this.network();
		if (network != null) {
			network.crafting().blueprintsChanged();
			if (!this.blueprints.isEmpty()) {
				Steps.finishNear((ServerLevel)this.level, this.worldPosition, "autocrafting/dispatcher");
			}
		}
	}

	@Override
	protected void networkStateChanged() {
		Network network = this.network();
		if (network != null) {
			network.crafting().blueprintsChanged();
		}
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	/** Gives one round of a blueprint to a machine or fabricator. Returns whether one took it. */
	boolean send(ServerLevel level, Blueprint blueprint) {
		for (int i = 0; i < Direction.values().length; i++) {
			Direction side = Direction.values()[(this.nextSide + i) % Direction.values().length];
			BlockPos pos = this.worldPosition.relative(side);
			if (!level.isLoaded(pos)) {
				continue;
			}

			boolean sent = blueprint.kind() == Blueprint.Kind.MACHINE
				? this.fill(level, pos, side.getOpposite(), blueprint)
				: level.getBlockEntity(pos) instanceof FabricatorBlockEntity fabricator && fabricator.accept(blueprint);
			if (sent) {
				this.nextSide = (this.nextSide + i + 1) % Direction.values().length;
				return true;
			}
		}

		return false;
	}

	private boolean fill(ServerLevel level, BlockPos pos, Direction side, Blueprint blueprint) {
		if (level.getBlockEntity(pos) instanceof NetworkDevice) {
			return false;
		}

		Storage<ItemVariant> items = ItemStorage.SIDED.find(level, pos, side);
		Storage<FluidVariant> fluids = FluidStorage.SIDED.find(level, pos, side);
		if (this.waits != Waits.NEVER) {
			Set<TransferVariant<?>> busy = new java.util.HashSet<>(blueprint.needs().keySet());
			if (this.waits == Waits.UNTIL_DONE) {
				busy.addAll(blueprint.gives().keySet());
			}

			if (holdsAny(items, busy) || holdsAny(fluids, busy)) {
				return false;
			}
		}

		try (Transaction transaction = Transaction.openOuter()) {
			for (Blueprint.Input input : blueprint.inputs()) {
				long amount = input.entry().amount();
				long moved = input.entry().key() instanceof ItemVariant item
					? items == null ? 0 : items.insert(item, amount, transaction)
					: fluids == null ? 0 : fluids.insert((FluidVariant)input.entry().key(), amount, transaction);
				if (moved < amount) {
					return false;
				}
			}

			transaction.commit();
			return true;
		}
	}

	private static <T extends TransferVariant<?>> boolean holdsAny(@Nullable Storage<T> storage, Set<TransferVariant<?>> keys) {
		if (storage != null) {
			for (StorageView<T> view : storage.nonEmptyViews()) {
				if (keys.contains(view.getResource())) {
					return true;
				}
			}
		}

		return false;
	}

	/** Collects what the jobs of the network wait for. */
	@Override
	protected void slowTick(ServerLevel level) {
		Network network = this.network();
		Stock stock = this.stock();
		if (network == null || stock == null) {
			return;
		}

		Map<TransferVariant<?>, Long> mine = new java.util.HashMap<>();
		this.blueprints().forEach(blueprint -> mine.putAll(blueprint.gives()));
		mine.keySet().retainAll(network.crafting().awaited());
		if (mine.isEmpty()) {
			return;
		}

		for (Direction side : Direction.values()) {
			BlockPos pos = this.worldPosition.relative(side);
			if (level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof NetworkDevice)) {
				StorageUtil.move(ItemStorage.SIDED.find(level, pos, side.getOpposite()), StockStorage.items(stock), mine::containsKey, Long.MAX_VALUE, null);
				StorageUtil.move(FluidStorage.SIDED.find(level, pos, side.getOpposite()), StockStorage.fluids(stock), mine::containsKey, Long.MAX_VALUE, null);
			}
		}
	}

	public Storage<ItemVariant> items(@Nullable Direction side) {
		return this.items;
	}

	public Storage<FluidVariant> fluids(@Nullable Direction side) {
		return this.fluids;
	}

	/** Whatever machines push into it goes into the network. */
	private class Input implements Stock {
		@Override
		public Map<TransferVariant<?>, Long> amounts() {
			return Map.of();
		}

		@Override
		public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
			Stock stock = DispatcherBlockEntity.this.stock();
			return stock == null ? 0 : stock.insert(key, amount, transaction);
		}

		@Override
		public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
			return 0;
		}

		@Override
		public void watch(Consumer<TransferVariant<?>> watcher) {
		}

		@Override
		public void unwatch(Consumer<TransferVariant<?>> watcher) {
		}
	}

	/** The machine that it feeds, for the list in a machine terminal. */
	public ItemStack machine() {
		if (this.level != null) {
			for (Direction side : Direction.values()) {
				BlockPos pos = this.worldPosition.relative(side);
				Block block = this.level.getBlockState(pos).getBlock();
				boolean feeds = this.level.getBlockEntity(pos) instanceof FabricatorBlockEntity
					|| !(this.level.getBlockEntity(pos) instanceof NetworkDevice) && ItemStorage.SIDED.find(this.level, pos, side.getOpposite()) != null;
				if (feeds) {
					return new ItemStack(block);
				}
			}
		}

		return new ItemStack(this.getBlockState().getBlock());
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new DispatcherMenu(containerId, inventory, this.blueprints, this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.blueprints);
		}
	}

	@Override
	public String settingsType() {
		return "DISPATCHER";
	}

	@Override
	public void writeSettings(ValueOutput output) {
		output.putInt("waits", this.waits.ordinal());
		output.putInt("priority", this.priority);
	}

	@Override
	public void readSettings(ValueInput input) {
		this.loadSettings(input);
		this.blueprintsChanged();
	}

	private void loadSettings(ValueInput input) {
		this.waits = Waits.values()[Math.floorMod(input.getIntOr("waits", 0), Waits.values().length)];
		this.priority = input.getIntOr("priority", 0);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.loadSettings(input);
		this.blueprints.getItems().clear();
		ContainerHelper.loadAllItems(input, this.blueprints.getItems());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.writeSettings(output);
		ContainerHelper.saveAllItems(output, this.blueprints.getItems());
	}
}
