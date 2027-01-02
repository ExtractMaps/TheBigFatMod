package com.extractmaps.bigfatmod.qol.client.sort;

import com.extractmaps.bigfatmod.qol.client.IconButton;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.mixin.client.AbstractContainerScreenAccessor;
import com.extractmaps.bigfatmod.qol.sort.DepositRequest;
import com.extractmaps.bigfatmod.qol.sort.SortRequest;
import com.extractmaps.bigfatmod.qol.sort.Sorting;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

/** Small buttons above the slots of chests and of the player's inventory. The server does the sorting, so they are only there if it has this mod too. */
public final class SortButtons {
	private static final int SIZE = 10;

	private SortButtons() {
	}

	public static void init() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (Setting.SORT_BUTTONS.isOn()
				&& screen instanceof AbstractContainerScreen<?> container
				&& !(screen instanceof CreativeModeInventoryScreen)
				&& client.player != null
				&& !client.player.isSpectator()
				&& ClientPlayNetworking.canSend(SortRequest.TYPE)) {
				addTo(container);
			}
		});
	}

	private static void addTo(AbstractContainerScreen<?> screen) {
		AbstractContainerMenu menu = screen.getMenu();
		List<Slot> storage = Sorting.storageSlots(menu);
		if (!storage.isEmpty()) {
			add(screen, storage, 0, "sort", new SortRequest(menu.containerId, false));
			add(screen, storage, 1, "deposit", new DepositRequest(menu.containerId));
		}
		List<Slot> own = Sorting.ownSlots(menu);
		if (!own.isEmpty()) {
			add(screen, own, 0, "sort", new SortRequest(menu.containerId, true));
		}
	}

	/** @param place 0 for the right end of the row above the slots, 1 for the place left of it */
	private static void add(AbstractContainerScreen<?> screen, List<Slot> slots, int place, String name, CustomPacketPayload request) {
		IconButton button = new IconButton(SIZE, name, Component.translatable("button.bigfatmod." + name), () -> ClientPlayNetworking.send(request));
		int right = slots.stream().mapToInt(slot -> slot.x).max().orElseThrow() + 16;
		int top = slots.stream().min(Comparator.comparingInt(slot -> slot.y)).orElseThrow().y;
		int x = right - SIZE - place * (SIZE + 2);
		// The usual place is taken by the trinket slots there.
		int y = screen.getMenu() instanceof InventoryMenu ? 5 : top - SIZE - 2;
		place(screen, button, x, y);
		// The recipe book moves the inventory to the side.
		ScreenEvents.beforeExtract(screen).register((Screen ignored, net.minecraft.client.gui.GuiGraphicsExtractor graphics) -> place(screen, button, x, y));
		Screens.getWidgets(screen).add(button);
	}

	private static void place(AbstractContainerScreen<?> screen, IconButton button, int x, int y) {
		AbstractContainerScreenAccessor position = (AbstractContainerScreenAccessor)screen;
		button.setPosition(position.bigfatmod$left() + x, position.bigfatmod$top() + y);
	}
}
