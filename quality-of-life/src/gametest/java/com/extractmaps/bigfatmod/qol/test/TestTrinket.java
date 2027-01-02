package com.extractmaps.bigfatmod.qol.test;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Stands in for a trinket of another mod that can be used while it is worn. It knows nothing of ours. */
public class TestTrinket implements ModInitializer {
	static UsableItem item;

	@Override
	public void onInitialize() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bigfatmod_qol-test", "usable_ring"));
		item = Registry.register(BuiltInRegistries.ITEM, key, new UsableItem(new Item.Properties().setId(key)));
	}

	static class UsableItem extends Item {
		UsableItem(Properties properties) {
			super(properties);
		}

		public void useWorn(ServerPlayer player, ItemStack stack) {
			player.giveExperienceLevels(1);
			player.getCooldowns().addCooldown(stack, 100);
		}
	}
}
