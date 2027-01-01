package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.fluid.SyncedBlockEntity;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A block of the steam age with a screen, and maybe with slots and fluid. */
public abstract class StationBlockEntity extends SyncedBlockEntity implements WorldlyContainer, MenuProvider {
	protected final Station station;
	protected final NonNullList<ItemStack> items;
	private final int[] allSlots;
	private final ContainerData menuData = new ContainerData() {
		@Override
		public int get(int id) {
			if (id < StationMenu.DATA_FLUID) {
				return StationBlockEntity.this.menuNumber(id);
			}

			List<FluidTank> tanks = StationBlockEntity.this.shownTanks();
			int tank = (id - StationMenu.DATA_FLUID) / 3;
			if (tank >= tanks.size()) {
				return 0;
			}

			FluidTank shown = tanks.get(tank);
			return switch ((id - StationMenu.DATA_FLUID) % 3) {
				case 0 -> BuiltInRegistries.FLUID.getId(shown.fluid());
				case 1 -> (int)(shown.amount * StationMenu.PER_BUCKET / FluidConstants.BUCKET);
				default -> (int)Math.min(StationMenu.STEPS, shown.amount * StationMenu.STEPS / Math.max(1, shown.getCapacity()));
			};
		}

		@Override
		public void set(int id, int value) {
			// Players only look at these numbers.
		}

		@Override
		public int getCount() {
			return StationMenu.DATA_COUNT;
		}
	};

	protected StationBlockEntity(BlockEntityType<?> type, Station station, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.station = station;
		this.items = NonNullList.withSize(station.slots(), ItemStack.EMPTY);
		this.allSlots = IntStream.range(0, station.slots()).toArray();
	}

	protected abstract void serverTick(ServerLevel level);

	/** One of the numbers of {@link StationMenu} that are not about fluid. */
	protected abstract int menuNumber(int id);

	/** Whether {@link #progress()} means anything now. */
	protected abstract boolean hasWork();

	/** What it is doing, in the words of its screen. The quality of life mod finds this and {@link #progress()} by name. */
	public Component status() {
		return this.station.statusText(this.menuNumber(StationMenu.DATA_STATUS), this.menuNumber(StationMenu.DATA_EXTRA));
	}

	/** How far the work is, from 0 to 1, or a negative number without work. For a firebox it is the fuel that is left. */
	public float progress() {
		return this.hasWork() ? Math.min(1.0F, (float)this.menuNumber(StationMenu.DATA_PROGRESS) / StationMenu.STEPS) : -1.0F;
	}

	/** The tanks its screen shows, at most two. */
	protected List<FluidTank> shownTanks() {
		return List.of();
	}

	/** What pipes and buckets get to, or null when it has no fluid. */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return null;
	}

	/** A button of the screen. */
	protected boolean pressButton(int button) {
		return false;
	}

	protected final ItemStack output() {
		return this.items.get(this.station.inputs());
	}

	protected final boolean hasRoomFor(ItemStack result) {
		ItemStack output = this.output();
		return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	protected final void addToOutput(ItemStack result) {
		if (this.output().isEmpty()) {
			this.items.set(this.station.inputs(), result);
		} else {
			this.output().grow(result.getCount());
		}
	}

	@Override
	public Component getDisplayName() {
		return this.getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new StationMenu(this.station, containerId, inventory, this, this.menuData, this);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return this.allSlots;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= this.station.inputs();
	}

	/** One kind of item never fills two input slots, so that hoppers leave room for the other. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot >= this.station.inputs() || this.level == null || !this.station.accepts(this.level, stack)) {
			return false;
		}

		return IntStream.range(0, this.station.inputs()).noneMatch(other -> other != slot && ItemStack.isSameItemSameComponents(this.items.get(other), stack));
	}

	@Override
	public int getContainerSize() {
		return this.items.size();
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
		if (!removed.isEmpty()) {
			this.setChanged();
		}

		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.items.set(slot, stack);
		stack.limitSize(this.getMaxStackSize(stack));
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
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
	}
}
