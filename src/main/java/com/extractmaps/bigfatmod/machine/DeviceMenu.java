package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardSlots;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The slots of a device's screen, and the numbers it shows. */
public class DeviceMenu extends AbstractContainerMenu {
	/** The numbers on the screen. */
	public enum Value {
		STORED,
		CAPACITY,
		MODE,
		EJECT,
		STATUS,
		/** NV a tick that is made, used or taken in. */
		IN,
		/** NV a tick that a battery gives. */
		OUT,
		/** One for each lane, from 0 to {@link #STEPS}. A generator shows the fuel that is left, and a turbine its speed. */
		LANE_0,
		LANE_1,
		LANE_2,
		LANE_3,
		/** Steam in a turbine, in millibuckets. For a laser drill, 1 if it takes everything. */
		FLUID,
		/** Counts up with each press of the button. An etcher uses it to pick a recipe, and a laser drill for its area. */
		CHOICE,
		/** What a matter compactor has squeezed, how many panels or helped blocks there are, or the height a drill is at. */
		AMOUNT,
		/** How much a matter compactor needs. */
		NEEDED
	}

	public static final int STEPS = 1000;
	public static final int BUTTON_MODE = 0;
	public static final int BUTTON_EJECT = 1;
	public static final int BUTTON_CHOICE = 2;
	/** Whether a laser drill takes only ores. */
	public static final int BUTTON_WHAT = 3;
	/** Can be divided evenly by any small number of recipes, so that none comes up twice in a row. */
	static final int CHOICES = 60;
	public static final int CARD_SLOTS = 3;
	/** To the right of the panel. */
	private static final int CARD_X = 181;
	public static final int SLOT_Y = 44;
	public static final int OUTPUT_X = 134;
	/** The nine slots of a laser drill. */
	static final int DRILL_X = 114;
	static final int DRILL_Y = 20;
	/** The electric furnace is taller, for its second row. */
	public static final int TALL = 18;
	/** The game sends 16 bits of each number, so every value is sent in two halves. */
	static final int DATA_COUNT = Value.values().length * 2;

	private final Device device;
	private final Container container;
	private final ContainerData data;
	private final @Nullable DeviceBlockEntity entity;
	private final Level level;

	public DeviceMenu(Device device, int containerId, Inventory inventory) {
		this(device, containerId, inventory, new SimpleContainer(device.slots()), new SimpleContainerData(DATA_COUNT), null);
	}

	DeviceMenu(Device device, int containerId, Inventory inventory, Container container, ContainerData data, @Nullable DeviceBlockEntity entity) {
		super(device.menu(), containerId);
		this.device = device;
		this.container = container;
		this.data = data;
		this.entity = entity;
		this.level = inventory.player.level();
		for (int i = 0; i < device.inputs(); i++) {
			int slot = i;
			this.addSlot(new Slot(container, i, inputX(device, i), inputY(device, i), Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					// Empty is fine: other mods ask this to find out whether an empty slot may be filled.
					return stack.isEmpty() || device.accepts(DeviceMenu.this.level, stack) && !isInOtherSlot(device, this.container, slot, stack);
				}
			});
		}

		if (device.hasOutput()) {
			for (int lane = 0; lane < device.lanes(); lane++) {
				boolean drill = device == Device.LASER_DRILL;
				int x = drill ? DRILL_X + lane % 3 * 18 : device.lanes() == 1 ? OUTPUT_X : inputX(device, lane) + 46;
				int y = drill ? DRILL_Y + lane / 3 * 18 : slotY(device, lane);
				this.addSlot(new Slot(container, device.inputs() + lane, x, y, Slot.Section.RESULT) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return false;
					}
				});
			}
		}

		this.addStandardInventorySlots(inventory, 8, 84 + extraHeight(device));
		if (device.takesCards()) {
			CardSlots cards = entity == null ? new CardSlots(CARD_SLOTS, DeviceBlockEntity.CARDS, () -> { }) : entity.cards;
			for (int i = 0; i < CARD_SLOTS; i++) {
				this.addSlot(cards.slot(i, CARD_X, 8 + i * 18));
			}
		}

		this.addDataSlots(data);
	}

	/** One kind of item never fills two slots of a lane, so that there is always room for the other ingredient. */
	static boolean isInOtherSlot(Device device, Container container, int slot, ItemStack stack) {
		int first = slot - slot % device.inputsPerLane();
		for (int other = first; other < first + device.inputsPerLane(); other++) {
			if (other != slot && ItemStack.isSameItemSameComponents(container.getItem(other), stack)) {
				return true;
			}
		}

		return false;
	}

	public static int extraHeight(Device device) {
		return device.lanes() > 1 ? TALL : 0;
	}

	public static int inputX(Device device, int slot) {
		if (device.lanes() > 1) {
			return 30 + slot % 2 * 72;
		}

		return switch (device.inputsPerLane()) {
			case 3 -> 30;
			case 2 -> 28 + slot * 18;
			default -> 36;
		};
	}

	/** Three inputs stand on top of each other. */
	private static int inputY(Device device, int slot) {
		return device.inputsPerLane() == 3 ? 18 + slot * 18 : slotY(device, slot);
	}

	public static int slotY(Device device, int lane) {
		return device.lanes() > 1 ? 40 + lane / 2 * 20 : SLOT_Y;
	}

	public Device device() {
		return this.device;
	}

	public long value(Value value) {
		int id = value.ordinal() * 2;
		return (this.data.get(id + 1) & 0xFFFFL) << 16 | this.data.get(id) & 0xFFFFL;
	}

	/** From 0 to 1. */
	public float lane(int lane) {
		return (float)this.value(Value.values()[Value.LANE_0.ordinal() + lane]) / STEPS;
	}

	public DeviceStatus status() {
		return DeviceStatus.values()[(int)this.value(Value.STATUS)];
	}

	/** What a machine can make of the items in its slots. */
	public List<MachineRecipe> recipes() {
		MachineRecipe.Kind kind = this.device.recipes();
		if (kind == null || this.device.lanes() != 1) {
			return List.of();
		}

		return kind.findAll(this.level, new MachineInput(IntStream.range(0, this.device.inputs()).mapToObj(this.container::getItem).toList()));
	}

	public RedstoneMode mode() {
		return RedstoneMode.values()[(int)this.value(Value.MODE)];
	}

	public boolean ejects() {
		return this.value(Value.EJECT) != 0;
	}

	/** The slots for cards come last. */
	public int cardSlots() {
		return this.device.takesCards() ? CARD_SLOTS : 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return this.entity != null && this.entity.pressButton(button);
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int inventoryStart = this.device.slots();
		int hotbarStart = inventoryStart + 27;
		int end = hotbarStart + 9;
		boolean moved;
		if (slotIndex >= end) {
			moved = this.moveItemStackTo(stack, inventoryStart, end, true);
		} else if (slotIndex >= inventoryStart && this.device.takesCards() && Card.of(stack) != null) {
			moved = this.moveItemStackTo(stack, end, this.slots.size(), false);
		} else if (slotIndex < inventoryStart) {
			moved = this.moveItemStackTo(stack, inventoryStart, end, slotIndex >= this.device.inputs());
		} else if (this.device.accepts(this.level, stack)) {
			moved = this.moveItemStackTo(stack, 0, this.device.inputs(), false);
		} else if (slotIndex < hotbarStart) {
			moved = this.moveItemStackTo(stack, hotbarStart, end, false);
		} else {
			moved = this.moveItemStackTo(stack, inventoryStart, hotbarStart, false);
		}

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		slot.onTake(player, stack);
		return before;
	}
}
