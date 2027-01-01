package com.extractmaps.bigfatmod.card;

import com.extractmaps.bigfatmod.registry.ModItems;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What an upgrade card does for the device or cell that it is in. */
public enum Card implements StringRepresentable {
	/** Lets redstone switch the device. */
	REDSTONE,
	/** One more row of filter slots. */
	FILTER_SIZE,
	SPEED,
	/** Uses less power. */
	POWER,
	/** Ignores damage, enchantments and names. */
	MATCH_ANY,
	/** The filter lists what to leave alone. */
	INVERT,
	/** Orders what is not in stock. */
	CRAFTING,
	/** Every kind gets the same room in a cell. */
	EVEN_SPLIT,
	/** What no longer fits is deleted. */
	OVERFLOW;

	public static final Codec<Card> CODEC = StringRepresentable.fromEnum(Card::values);
	public static final StreamCodec<ByteBuf, Card> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Card::ordinal);

	@Override
	public String getSerializedName() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Item item() {
		return ModItems.CARDS.get(this);
	}

	public static @Nullable Card of(ItemStack stack) {
		return stack.getItem() instanceof CardItem item ? item.card() : null;
	}
}
