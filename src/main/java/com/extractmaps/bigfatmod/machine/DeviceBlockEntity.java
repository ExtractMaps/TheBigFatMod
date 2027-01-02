package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardSlots;
import com.extractmaps.bigfatmod.progression.Steps;
import java.util.Map;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What all devices share: power, slots, a screen, redstone control and pushing items out. */
public abstract class DeviceBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider, PowerHolder {
	private static final int EJECT_INTERVAL = 8;
	/** It keeps looking busy for this long, or it would flicker when it only gets power now and then. */
	private static final int BUSY_TICKS = 10;
	/** Players hear about missing power after this long. */
	private static final int WARN_AFTER = 60;

	protected final Device device;
	/** How many of each fit into a machine. */
	static final Map<Card, Integer> CARDS = Map.of(Card.SPEED, 3, Card.POWER, 3);

	protected final NonNullList<ItemStack> items;
	final CardSlots cards = new CardSlots(DeviceMenu.CARD_SLOTS, CARDS, this::cardsChanged);
	private final int[] allSlots;
	protected long power;
	private RedstoneMode mode = RedstoneMode.ALWAYS;
	private boolean eject;
	private DeviceStatus status = DeviceStatus.IDLE;
	private int busy;
	private int withoutPower;
	private final ContainerData menuData = new ContainerData() {
		@Override
		public int get(int id) {
			long value = DeviceBlockEntity.this.value(Value.values()[id / 2]);
			return (int)(id % 2 == 0 ? value & 0xFFFF : value >> 16 & 0xFFFF);
		}

		@Override
		public void set(int id, int value) {
			// Players only look at these numbers.
		}

		@Override
		public int getCount() {
			return DeviceMenu.DATA_COUNT;
		}
	};

	protected DeviceBlockEntity(BlockPos pos, BlockState state) {
		super(((DeviceBlock)state.getBlock()).device().blockEntity(), pos, state);
		this.device = ((DeviceBlock)state.getBlock()).device();
		this.items = NonNullList.withSize(this.device.slots(), ItemStack.EMPTY);
		this.allSlots = IntStream.range(0, this.device.slots()).toArray();
	}

	/** Does one tick of work. Only called while redstone allows it. */
	protected abstract DeviceStatus work(ServerLevel level);

	/** How far a lane is, from 0 to 1. */
	protected abstract float laneProgress(int lane);

	protected void serverTick(ServerLevel level) {
		DeviceStatus now = this.mode.allows(level.hasNeighborSignal(this.worldPosition)) ? this.work(level) : DeviceStatus.OFF;
		this.busy = now == DeviceStatus.WORKING ? BUSY_TICKS : now == DeviceStatus.OFF ? 0 : Math.max(0, this.busy - 1);
		this.status = now == DeviceStatus.NO_POWER && this.busy > 0 ? DeviceStatus.WORKING : now;
		this.withoutPower = this.status == DeviceStatus.NO_POWER ? this.withoutPower + 1 : 0;
		if (this.withoutPower == WARN_AFTER) {
			LowPowerWarning.send(level, this.worldPosition, this.getDisplayName());
		}

		if (this.getBlockState().hasProperty(MachineBlock.LIT) && this.getBlockState().getValue(MachineBlock.LIT) != this.busy > 0) {
			level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(MachineBlock.LIT, this.busy > 0));
		}

		if (this.eject && (level.getGameTime() + this.worldPosition.asLong()) % EJECT_INTERVAL == 0) {
			this.pushItemsOut(level);
		}
	}

	private void pushItemsOut(ServerLevel level) {
		for (Direction side : Direction.values()) {
			if (IntStream.range(this.device.inputs(), this.device.slots()).allMatch(slot -> this.items.get(slot).isEmpty())) {
				return;
			}

			if (this.isFedFrom(level, side)) {
				continue;
			}

			var target = ItemStorage.SIDED.find(level, this.worldPosition.relative(side), side.getOpposite());
			if (target != null) {
				StorageUtil.move(ContainerStorage.of(this, side), target, item -> true, Long.MAX_VALUE, null);
			}
		}
	}

	/** Whether a hopper or dropper on that side points at this. Finished items in there would only block the line. */
	private boolean isFedFrom(ServerLevel level, Direction side) {
		BlockState state = level.getBlockState(this.worldPosition.relative(side));
		return state.getBlock() instanceof HopperBlock && state.getValue(HopperBlock.FACING) == side.getOpposite()
			|| state.getBlock() instanceof DispenserBlock && state.getValue(DispenserBlock.FACING) == side.getOpposite();
	}

	boolean pressButton(int button) {
		if (button == DeviceMenu.BUTTON_MODE && this.device.hasMode()) {
			this.mode = this.mode.next();
		} else if (button == DeviceMenu.BUTTON_EJECT && this.device.hasOutput()) {
			this.eject = !this.eject;
		} else {
			return false;
		}

		this.setChanged();
		return true;
	}

	protected long value(Value value) {
		return switch (value) {
			case STORED -> this.stored();
			case CAPACITY -> this.capacity();
			case MODE -> this.mode.ordinal();
			case EJECT -> this.eject ? 1 : 0;
			case STATUS -> this.status.ordinal();
			case LANE_0, LANE_1, LANE_2, LANE_3 -> {
				int lane = value.ordinal() - Value.LANE_0.ordinal();
				yield lane < Math.max(1, this.device.lanes()) ? (long)(Math.clamp(this.laneProgress(lane), 0.0F, 1.0F) * DeviceMenu.STEPS) : 0;
			}
			case IN, OUT, FLUID, CHOICE, AMOUNT, NEEDED -> 0;
		};
	}

	public DeviceStatus deviceStatus() {
		return this.status;
	}

	/** What it is doing and how much power it has. The quality of life mod finds this and {@link #progress()} by name. */
	public Component status() {
		return Component.translatable(
			"gui.bigfatmod.status_and_power",
			this.device.statusText(this.status, Power.shortNumber(this.value(Value.IN))),
			Device.amountText(this.stored(), this.capacity())
		);
	}

	/** How far the work is, from 0 to 1, or a negative number without work. */
	public abstract float progress();

	@Override
	public Role role() {
		return this.device.role();
	}

	@Override
	public long stored() {
		return this.power;
	}

	@Override
	public long capacity() {
		return this.device.capacity();
	}

	@Override
	public long insert(long amount) {
		long moved = Math.clamp(this.device.capacity() - this.power, 0, amount);
		if (moved > 0) {
			this.power += moved;
			this.setChangedQuietly();
		}

		return moved;
	}

	/** Saves it later, without telling the blocks around it. Power changes every tick. */
	protected final void setChangedQuietly() {
		if (this.level != null) {
			this.level.blockEntityChanged(this.worldPosition);
		}
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new DeviceMenu(this.device, containerId, inventory, this, this.menuData, this);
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
		return slot >= this.device.inputs();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot < this.device.inputs()
			&& this.level != null
			&& this.device.accepts(this.level, stack)
			&& !DeviceMenu.isInOtherSlot(this.device, this, slot, stack);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.cards);
		}
	}

	private void cardsChanged() {
		this.setChanged();
		if (this.level instanceof ServerLevel serverLevel && !this.cards.isEmpty()) {
			Steps.finishNear(serverLevel, this.worldPosition, "network/card");
		}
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
		this.cards.load(input);
		this.power = Math.clamp(input.getLongOr("power", 0), 0, this.device.capacity());
		this.mode = RedstoneMode.values()[Math.clamp(input.getIntOr("redstone_mode", 0), 0, RedstoneMode.values().length - 1)];
		this.eject = input.getBooleanOr("eject", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		if (!this.cards.isEmpty()) {
			this.cards.write(output);
		}
		output.putLong("power", this.power);
		output.putInt("redstone_mode", this.mode.ordinal());
		output.putBoolean("eject", this.eject);
	}
}
