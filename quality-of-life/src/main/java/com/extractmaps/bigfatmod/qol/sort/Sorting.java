package com.extractmaps.bigfatmod.qol.sort;

import com.extractmaps.bigfatmod.qol.tooltip.ItemCategory;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Sorts chests and inventories by category, then by tier with the best first, then by item. */
public final class Sorting {
	/** Smaller ones are machines, where every slot has its own use. */
	private static final int SMALLEST_STORAGE = 18;
	private static final Comparator<ItemStack> ORDER = Comparator.<ItemStack, ItemCategory>comparing(ItemCategory::of)
		.thenComparing(ItemTier::of, Comparator.reverseOrder())
		.thenComparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
		.thenComparing(stack -> stack.getHoverName().getString())
		.thenComparing(ItemStack::getCount, Comparator.reverseOrder());

	private Sorting() {
	}

	/** The slots of the player's inventory without the hotbar, armour and offhand. */
	public static List<Slot> ownSlots(AbstractContainerMenu menu) {
		return menu.slots.stream()
			.filter(slot -> slot.container instanceof Inventory && slot.getContainerSlot() >= Inventory.getSelectionSize() && slot.getContainerSlot() < Inventory.INVENTORY_SIZE)
			.toList();
	}

	/** The slots of a chest, barrel, shulker box or the like, or an empty list if the open screen is something else. */
	public static List<Slot> storageSlots(AbstractContainerMenu menu) {
		List<Slot> slots = menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory)).toList();
		if (slots.isEmpty() || slots.size() < SMALLEST_STORAGE && !(menu instanceof ChestMenu)) {
			return List.of();
		}
		Container container = slots.getFirst().container;
		return slots.stream().allMatch(slot -> slot.container == container && !slot.isFake()) ? slots : List.of();
	}

	public static void sort(ServerPlayer player, int menuId, boolean ownItems) {
		AbstractContainerMenu menu = openMenu(player, menuId);
		if (menu != null) {
			sort(player, ownItems ? ownSlots(menu) : storageSlots(menu));
			menu.broadcastChanges();
		}
	}

	private static void sort(Player player, List<Slot> all) {
		List<Slot> slots = all.stream().filter(slot -> slot.mayPickup(player)).toList();
		List<ItemStack> stacks = new ArrayList<>();
		for (Slot slot : slots) {
			if (slot.hasItem()) {
				stacks.add(slot.getItem().copy());
			}
		}

		// Fill up stacks that were started. This never makes more of them, so they always fit.
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack stack = stacks.get(i);
			for (int j = stacks.size() - 1; j > i; j--) {
				ItemStack other = stacks.get(j);
				int moved = Math.min(slots.getFirst().getMaxStackSize(stack) - stack.getCount(), other.getCount());
				if (moved > 0 && ItemStack.isSameItemSameComponents(stack, other)) {
					stack.grow(moved);
					other.shrink(moved);
					if (other.isEmpty()) {
						stacks.remove(j);
					}
				}
			}
		}
		stacks.sort(ORDER);

		for (int i = 0; i < stacks.size(); i++) {
			if (!slots.get(i).mayPlace(stacks.get(i))) {
				return;
			}
		}
		for (int i = 0; i < slots.size(); i++) {
			slots.get(i).set(i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
		}
	}

	public static void deposit(ServerPlayer player, int menuId) {
		AbstractContainerMenu menu = openMenu(player, menuId);
		if (menu == null) {
			return;
		}

		Set<Item> known = new HashSet<>();
		for (Slot slot : storageSlots(menu)) {
			if (slot.hasItem()) {
				known.add(slot.getItem().getItem());
			}
		}
		for (Slot slot : ownSlots(menu)) {
			if (slot.hasItem() && known.contains(slot.getItem().getItem()) && slot.mayPickup(player)) {
				menu.quickMoveStack(player, slot.index);
			}
		}
		menu.broadcastChanges();
	}

	@Nullable
	private static AbstractContainerMenu openMenu(ServerPlayer player, int menuId) {
		AbstractContainerMenu menu = player.containerMenu;
		return menu.containerId == menuId && !player.isSpectator() && menu.stillValid(player) ? menu : null;
	}
}
