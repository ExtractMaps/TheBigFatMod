package com.extractmaps.bigfatmod.qol.trinket;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Uses a trinket while it is worn. It is found by the name of its method, so that the items of other mods don't need this one. */
public final class WornUse {
	/** {@code public void useWorn(ServerPlayer player, ItemStack stack)} in the class of the item. */
	private static final ClassValue<Optional<Method>> METHOD = new ClassValue<>() {
		@Override
		protected Optional<Method> computeValue(Class<?> type) {
			try {
				Method method = type.getMethod("useWorn", ServerPlayer.class, ItemStack.class);
				method.setAccessible(true);
				return Optional.of(method);
			} catch (NoSuchMethodException e) {
				return Optional.empty();
			}
		}
	};

	private WornUse() {
	}

	/** Uses the first worn trinket that can be used and is not cooling down. */
	public static void useFirst(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		boolean found = false;
		for (TrinketSlot slot : TrinketSlot.values()) {
			ItemStack stack = TrinketContainer.of(player).get(slot);
			Method method = METHOD.get(stack.getItem().getClass()).orElse(null);
			if (stack.isEmpty() || method == null) {
				continue;
			}
			found = true;
			if (!player.getCooldowns().isOnCooldown(stack)) {
				use(method, player, stack);
				return;
			}
		}
		if (!found) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.no_usable_trinket"));
		}
	}

	private static void use(Method method, ServerPlayer player, ItemStack stack) {
		try {
			method.invoke(stack.getItem(), player, stack);
		} catch (InvocationTargetException | IllegalAccessException e) {
			throw new IllegalStateException("Could not use " + stack, e);
		}
	}
}
