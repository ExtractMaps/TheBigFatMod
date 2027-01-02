package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;

/** Gives its name to one of our machines, or to a mob like a name tag does. */
public class NamePlateItem extends Item implements BlockTool {
	public NamePlateItem(Item.Properties properties) {
		super(properties);
	}

	/** What a block is called: the name on its plate, or the one that all of them have. */
	public static Component nameOf(BlockEntity entity) {
		Component name = entity.components().get(DataComponents.CUSTOM_NAME);
		return name == null ? entity.getBlockState().getBlock().getName() : name;
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		BlockEntity entity = level.getBlockEntity(hit.getBlockPos());
		return stack.has(DataComponents.CUSTOM_NAME) && entity != null && BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getNamespace().equals(BigFatMod.MOD_ID);
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		BlockEntity entity = player.level().getBlockEntity(pos);
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		entity.setComponents(DataComponentMap.builder().addAll(entity.components()).set(DataComponents.CUSTOM_NAME, name).build());
		entity.setChanged();
		stack.consume(1, player);
		player.level().playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
		player.sendOverlayMessage(Component.translatable("message.bigfatmod.name_plate", name));
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (name == null || target instanceof Player || !target.getType().canSerialize()) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide() && target.isAlive()) {
			target.setCustomName(name);
			if (target instanceof Mob mob) {
				mob.setPersistenceRequired();
			}
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Component.translatable("item.bigfatmod.name_plate.hint").withStyle(ChatFormatting.GRAY));
	}
}
