package com.extractmaps.bigfatmod.realm;

import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Takes its user into a pocket realm, and back to the same place again. */
public class QuantumRingItem extends Item {
	private static final int COOLDOWN = 40;

	public QuantumRingItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			this.useWorn(serverPlayer, player.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	/** The quality of life mod finds this by name, and calls it for a ring that is worn. */
	public void useWorn(ServerPlayer player, ItemStack stack) {
		if (player.getCooldowns().isOnCooldown(stack)) {
			return;
		}
		Realms realms = Realms.of(player.level().getServer());
		if (player.isShiftKeyDown()) {
			this.chooseNext(player, stack, realms);
			return;
		}
		player.getCooldowns().addCooldown(stack, COOLDOWN);
		if (player.level().dimension() == Realms.DIMENSION) {
			realms.leave(player);
			return;
		}
		List<Realm> open = realms.openTo(player);
		UUID chosen = stack.get(ModComponents.REALM);
		Realm realm = open.stream().filter(each -> each.owner.equals(chosen)).findFirst().orElse(open.getFirst());
		if (realms.enter(player, realm)) {
			Steps.finish(player, "far_end/quantum_ring");
		}
	}

	private void chooseNext(ServerPlayer player, ItemStack stack, Realms realms) {
		List<Realm> open = realms.openTo(player);
		UUID chosen = stack.get(ModComponents.REALM);
		int now = 0;
		for (int i = 0; i < open.size(); i++) {
			now = open.get(i).owner.equals(chosen) ? i : now;
		}
		Realm next = open.get((now + 1) % open.size());
		stack.set(ModComponents.REALM, next.owner);
		player.sendOverlayMessage(
			next.owner.equals(player.getUUID()) ? Component.translatable("message.bigfatmod.realm.own") : Component.translatable("gui.bigfatmod.realm.of", next.name)
		);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Component.translatable("item.bigfatmod.quantum_ring.hint").withStyle(ChatFormatting.GRAY));
	}
}
