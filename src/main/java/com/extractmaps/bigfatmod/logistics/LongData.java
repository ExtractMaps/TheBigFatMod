package com.extractmaps.bigfatmod.logistics;

import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** Large numbers for a screen. The game sends 16 bits of each value, so every number takes four of them. */
public final class LongData {
	private static final int PARTS = 4;

	private LongData() {
	}

	public static ContainerData of(List<LongSupplier> numbers) {
		return new ContainerData() {
			@Override
			public int get(int id) {
				return (int)(numbers.get(id / PARTS).getAsLong() >> id % PARTS * 16 & 0xFFFF);
			}

			@Override
			public void set(int id, int value) {
				// Players only look at these numbers.
			}

			@Override
			public int getCount() {
				return numbers.size() * PARTS;
			}
		};
	}

	public static ContainerData empty(int numbers) {
		return new SimpleContainerData(numbers * PARTS);
	}

	public static long read(ContainerData data, int number) {
		long value = 0;
		for (int i = PARTS - 1; i >= 0; i--) {
			value = value << 16 | data.get(number * PARTS + i) & 0xFFFF;
		}

		return value;
	}
}
