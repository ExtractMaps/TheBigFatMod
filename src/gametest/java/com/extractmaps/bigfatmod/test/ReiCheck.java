package com.extractmaps.bigfatmod.test;

import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.Item;

/** Only loaded when Roughly Enough Items is there. */
final class ReiCheck {
	private ReiCheck() {
	}

	/** What the + button of the first crafting recipe for this item does. */
	static boolean fill(AbstractContainerScreen<?> screen, Item result) {
		for (var displays : DisplayRegistry.getInstance().getAll().values()) {
			for (Display display : displays) {
				if (!display.getCategoryIdentifier().toString().contains("crafting") || display.getOutputEntries().stream().noneMatch(out -> out.stream().anyMatch(stack -> EntryStacks.equalsFuzzy(stack, EntryStacks.of(result))))) {
					continue;
				}

				for (TransferHandler handler : TransferHandlerRegistry.getInstance()) {
					if (handler.handle(TransferHandler.Context.create(true, false, screen, display)).isSuccessful()) {
						return true;
					}
				}
			}
		}

		return false;
	}
}
