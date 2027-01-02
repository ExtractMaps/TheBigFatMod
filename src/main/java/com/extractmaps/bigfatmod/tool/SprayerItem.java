package com.extractmaps.bigfatmod.tool;

import net.minecraft.world.level.material.MapColor;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Paints cables and building blocks with the dyes that its user carries, or cleans them. */
public class SprayerItem extends Item implements BlockTool {
	/** Blocks whose name begins with a colour. */
	public static final TagKey<Block> PAINTABLE = TagKey.create(Registries.BLOCK, BigFatMod.id("paintable"));
	public static final int BLOCKS_PER_DYE = 8;

	/**
	 * What is in a sprayer.
	 *
	 * @param color empty for cleaning
	 * @param left how many more blocks the last dye is enough for
	 */
	public record Paint(Optional<DyeColor> color, int left) {
		public static final Paint NONE = new Paint(Optional.empty(), 0);
		public static final Codec<Paint> CODEC = RecordCodecBuilder.create(
			i -> i.group(DyeColor.CODEC.optionalFieldOf("color").forGetter(Paint::color), Codec.intRange(0, BLOCKS_PER_DYE).optionalFieldOf("left", 0).forGetter(Paint::left)).apply(i, Paint::new)
		);
		public static final StreamCodec<ByteBuf, Paint> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.optional(DyeColor.STREAM_CODEC), Paint::color, ByteBufCodecs.VAR_INT, Paint::left, Paint::new
		);

		Component text() {
			return Component.translatable(this.color.map(color -> "color.minecraft." + color.getName()).orElse("item.bigfatmod.color_sprayer.clean"));
		}
	}

	public SprayerItem(Item.Properties properties) {
		super(properties);
	}

	private static Paint paint(ItemStack stack) {
		return stack.getOrDefault(ModComponents.PAINT, Paint.NONE);
	}

	/** The same block in another colour, or null if there is none. */
	public static @Nullable Block painted(Block block, @Nullable DyeColor color) {
		if (block == ModBlocks.NETWORK_CABLE || ModBlocks.COLORED_CABLES.containsValue(block)) {
			Block cable = color == null ? ModBlocks.NETWORK_CABLE : ModBlocks.COLORED_CABLES.get(color);
			return cable == block ? null : cable;
		} else if (!block.defaultBlockState().is(PAINTABLE)) {
			return null;
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		String plain = id.getPath();
		for (DyeColor each : DyeColor.values()) {
			// The longer names go first: light_blue_wool is not blue.
			String start = each.getName() + "_";
			if (plain.startsWith(start)) {
				plain = plain.substring(start.length());
				break;
			}
		}
		if (color == null) {
			plain = plain.replace("stained_", "");
		} else if (plain.startsWith("glass")) {
			plain = color.getName() + "_stained_" + plain;
		} else {
			plain = color.getName() + "_" + plain;
		}
		Block made = BuiltInRegistries.BLOCK.getOptional(id.withPath(plain)).orElse(null);
		return made == block ? null : made;
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		return !player.isShiftKeyDown() && painted(level.getBlockState(hit.getBlockPos()).getBlock(), paint(stack).color.orElse(null)) != null;
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		ServerLevel level = player.level();
		BlockPos pos = hit.getBlockPos();
		Paint paint = paint(stack);
		DyeColor color = paint.color.orElse(null);
		BlockState before = level.getBlockState(pos);
		Block made = painted(before.getBlock(), color);
		if (made == null) {
			return;
		}
		if (color != null && !player.isCreative()) {
			int left = paint.left;
			if (left == 0) {
				ItemStack dye = findDye(player.getInventory(), color);
				if (dye.isEmpty()) {
					player.sendOverlayMessage(Component.translatable("message.bigfatmod.sprayer.empty", paint.text()));
					return;
				}
				dye.shrink(1);
				left = BLOCKS_PER_DYE;
			}
			stack.set(ModComponents.PAINT, new Paint(paint.color, left - 1));
		}

		BlockEntity entity = level.getBlockEntity(pos);
		CompoundTag saved = entity == null ? null : entity.saveWithFullMetadata(level.registryAccess());
		level.setBlock(pos, Block.updateFromNeighbourShapes(made.withPropertiesOf(before), level, pos), Block.UPDATE_ALL);
		if (saved != null && level.getBlockEntity(pos) instanceof BlockEntity fresh && fresh.getType() == entity.getType()) {
			fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
			fresh.setChanged();
			level.sendBlockUpdated(pos, fresh.getBlockState(), fresh.getBlockState(), Block.UPDATE_CLIENTS);
		}
		level.playSound(null, pos, color == null ? SoundEvents.BUCKET_EMPTY : SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
		if (ModBlocks.COLORED_CABLES.containsValue(made)) {
			Steps.finish(player, "far_end/color_sprayer");
		}
	}

	private static ItemStack findDye(Inventory inventory, DyeColor color) {
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).get(DataComponents.DYE) == color) {
				return inventory.getItem(i);
			}
		}
		return ItemStack.EMPTY;
	}

	/** The next colour that its user has dye for. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isShiftKeyDown()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack = player.getItemInHand(hand);
			Paint now = paint(stack);
			List<Optional<DyeColor>> choices = new ArrayList<>();
			choices.add(Optional.empty());
			for (DyeColor color : DyeColor.values()) {
				if (player.isCreative() || now.color.filter(color::equals).isPresent() || !findDye(player.getInventory(), color).isEmpty()) {
					choices.add(Optional.of(color));
				}
			}
			Optional<DyeColor> next = choices.get((choices.indexOf(now.color) + 1) % choices.size());
			// What was left of the last colour is lost.
			Paint paint = next.equals(now.color) ? now : new Paint(next, 0);
			stack.set(ModComponents.PAINT, paint);
			serverPlayer.sendOverlayMessage(choices.size() == 1 ? Component.translatable("message.bigfatmod.sprayer.no_dye") : paint.text());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return paint(stack).color.isPresent();
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13.0F * paint(stack).left / BLOCKS_PER_DYE);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return paint(stack).color.map(color -> MapColor.DYE_TO_DEFAULT_COLOR.pick(color).col).orElse(0xFFFFFF);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(paint(stack).text());
		builder.accept(Component.translatable("item.bigfatmod.color_sprayer.hint").withStyle(ChatFormatting.GRAY));
	}
}
