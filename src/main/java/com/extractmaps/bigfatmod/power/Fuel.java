package com.extractmaps.bigfatmod.power;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/** Anything that burns in a furnace. */
public final class Fuel {
	private Fuel() {
	}

	public static boolean isFuel(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	/**
	 * Uses up one item of fuel in a slot, and leaves an empty bucket there if it came in one.
	 *
	 * @return how many ticks it burns in a furnace, or 0 if nothing was used
	 */
	public static <T extends BlockEntity & Container> int burnOne(ServerLevel level, T burner, int slot) {
		ItemStack fuel = burner.getItem(slot);
		if (!isFuel(fuel)) {
			return 0;
		}

		LootContext context = new LootContext.Builder(
				new LootParams.Builder(level)
					.withParameter(LootContextParams.BLOCK_STATE, burner.getBlockState())
					.withParameter(LootContextParams.BLOCK_ENTITY, burner)
					.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(burner.getBlockPos()))
					.withParameter(LootContextParams.CONTAINER, burner)
					.create(LootContextParamSets.CONTAINER_PROCESS)
			)
			.create(Optional.empty());
		int time = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
		if (time <= 0) {
			return 0;
		}

		ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);
		if (fuel.isEmpty()) {
			burner.setItem(slot, remainder == null ? ItemStack.EMPTY : remainder.create());
		}

		burner.setChanged();
		return time;
	}
}
