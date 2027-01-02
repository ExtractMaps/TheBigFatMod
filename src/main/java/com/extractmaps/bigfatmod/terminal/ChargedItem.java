package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.registry.ModComponents;
import net.minecraft.world.item.ItemStack;

/** An item that runs on power from a charger. */
public interface ChargedItem {
	int BAR_COLOR = 0x3F8FE0;

	long powerCapacity();

	static long power(ItemStack stack) {
		return stack.getOrDefault(ModComponents.POWER, 0L);
	}

	/** Takes all of it or nothing. */
	static boolean use(ItemStack stack, long amount) {
		long power = power(stack);
		if (power < amount) {
			return false;
		}
		stack.set(ModComponents.POWER, power - amount);
		return true;
	}

	static boolean isFull(ItemStack stack) {
		return stack.getItem() instanceof ChargedItem item && power(stack) >= item.powerCapacity();
	}

	default int barWidth(ItemStack stack) {
		return (int)Math.round(13.0 * power(stack) / this.powerCapacity());
	}
}
