package com.extractmaps.bigfatmod.card;

import com.extractmaps.bigfatmod.registry.ModComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Carries the settings of one device to others of the same sort. */
public class SettingsCardItem extends Item {
	/** @param name what the settings came from */
	public record Settings(String type, String name, CompoundTag values) {
		public static final Codec<Settings> CODEC = RecordCodecBuilder.create(
			i -> i.group(
				Codec.STRING.fieldOf("type").forGetter(Settings::type), Codec.STRING.fieldOf("name").forGetter(Settings::name), CompoundTag.CODEC.fieldOf("values").forGetter(Settings::values)
			).apply(i, Settings::new)
		);
		public static final StreamCodec<ByteBuf, Settings> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Settings::type, ByteBufCodecs.STRING_UTF8, Settings::name, ByteBufCodecs.COMPOUND_TAG, Settings::values, Settings::new
		);
	}

	public SettingsCardItem(Item.Properties properties) {
		super(properties);
	}

	/** Sneaking copies, and otherwise it pastes. Only called on the server. */
	public static void use(ItemStack card, BlockEntity entity, Player player) {
		if (!(entity instanceof Configurable device)) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.settings_card.nothing"));
			return;
		}

		var registries = entity.getLevel().registryAccess();
		if (player.isShiftKeyDown()) {
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
			device.writeSettings(output);
			card.set(ModComponents.SETTINGS, new Settings(device.settingsType(), entity.getBlockState().getBlock().getDescriptionId(), output.buildResult()));
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.settings_card.copied"));
			return;
		}

		Settings settings = card.get(ModComponents.SETTINGS);
		if (settings == null) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.settings_card.empty"));
		} else if (!settings.type.equals(device.settingsType())) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.settings_card.other", Component.translatable(settings.name)));
		} else {
			device.readSettings(TagValueInput.create(ProblemReporter.DISCARDING, registries, settings.values));
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.settings_card.pasted"));
		}
	}

	/** While sneaking, the game asks the item before the block. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		BlockEntity entity = context.getLevel().getBlockEntity(context.getClickedPos());
		if (!(entity instanceof Configurable) || context.getPlayer() == null) {
			return super.useOn(context);
		}

		if (!context.getLevel().isClientSide()) {
			use(context.getItemInHand(), entity, context.getPlayer());
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		Settings settings = stack.get(ModComponents.SETTINGS);
		builder.accept(
			(settings == null ? Component.translatable("item.bigfatmod.settings_card.empty") : Component.translatable("item.bigfatmod.settings_card.from", Component.translatable(settings.name)))
				.withStyle(ChatFormatting.GRAY)
		);
	}
}
