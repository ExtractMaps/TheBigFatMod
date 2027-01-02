package com.extractmaps.bigfatmod.qol.client.tooltip;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.tooltip.ItemCategory;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/** Puts the tier and the category of an item in its tooltip, and the levels of enchantments on small plates. */
public final class Tooltips {
	/** Moves the next letter of a tag one pixel back, so that the pieces of the plate touch. It has no width in any other font. */
	public static final String JOIN = "\u200c";
	private static final String LEFT_END = "\ue000";
	private static final String RIGHT_END = "\ue001";
	private static final FontDescription TAG_FONT = new FontDescription.Resource(QualityOfLife.id("tag"));
	private static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

	private static final int LOW_LEVEL = 0x86E070;
	private static final int HIGH_LEVEL = 0x6FBEFF;
	private static final int FULL_LEVEL = 0xFFC74A;
	private static final int CURSE = 0xFF6A50;

	private Tooltips() {
	}

	public static void init() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (DurabilityBar.of(stack) != null) {
				// The line that the game adds with F3 and H says the same.
				lines.removeIf(line -> line.getContents() instanceof TranslatableContents text && text.getKey().equals("item.durability"));
			}
			if (Setting.TOOLTIPS.isOn() && !stack.isEmpty() && !lines.isEmpty()) {
				decorate(stack, lines);
			}
		});
	}

	/** The frame for an item, unless the item already asks for one of its own. */
	@Nullable
	public static Identifier style(@Nullable Identifier own, ItemStack stack) {
		return own != null || !Setting.TOOLTIPS.isOn() || stack.isEmpty() ? own : ItemTier.of(stack).style();
	}

	private static void decorate(ItemStack stack, List<Component> lines) {
		ItemTier tier = ItemTier.of(stack);
		ItemCategory category = ItemCategory.of(stack);

		Component name = lines.getFirst();
		TextColor gameColor = TextColor.fromLegacyFormat(stack.getRarity().color());
		if (tier != ItemTier.COMMON && gameColor.equals(name.getStyle().getColor())) {
			lines.set(0, name.copy().withColor(tier.color()));
		}

		plateLevels(stack.get(DataComponents.ENCHANTMENTS), lines);
		plateLevels(stack.get(DataComponents.STORED_ENCHANTMENTS), lines);

		lines.add(
			Component.empty()
				.append(tag(Component.translatable("tooltip.bigfatmod.tier." + tier.key()).getString(), tier.color()))
				.append(" ")
				.append(tag(Component.translatable("tooltip.bigfatmod.category." + category.key()).getString(), category.color()))
		);
	}

	private static void plateLevels(@Nullable ItemEnchantments enchantments, List<Component> lines) {
		if (enchantments == null) {
			return;
		}

		for (var entry : enchantments.entrySet()) {
			Holder<Enchantment> enchantment = entry.getKey();
			int level = entry.getIntValue();
			int highest = enchantment.value().getMaxLevel();
			if (highest == 1 && level == 1 || level < 1 || level > NUMERALS.length) {
				continue;
			}

			int line = lines.indexOf(Enchantment.getFullname(enchantment, level));
			if (line < 0) {
				continue;
			}

			boolean curse = enchantment.is(EnchantmentTags.CURSE);
			int color = curse ? CURSE : level >= highest ? FULL_LEVEL : level * 2 > highest ? HIGH_LEVEL : LOW_LEVEL;
			Style style = lines.get(line).getStyle();
			lines.set(
				line, Component.empty().append(enchantment.value().description().copy().withStyle(style)).append(" ").append(tag(NUMERALS[level - 1], color))
			);
		}
	}

	/** The text of a line without the signs that only draw the plates. */
	public static String plain(String line) {
		return line.replace(JOIN, "").replace(LEFT_END, "").replace(RIGHT_END, "");
	}

	/** A word on a plate in the given colour. */
	public static MutableComponent tag(String word, int color) {
		String letters = word.toUpperCase(Locale.ROOT).codePoints().mapToObj(Character::toString).collect(Collectors.joining(JOIN));
		// Languages that are written from right to left have their ends swapped by the game, so leave those without ends.
		String text = Language.getInstance().isDefaultRightToLeft() ? letters : LEFT_END + JOIN + letters + JOIN + RIGHT_END;
		return Component.literal(text).withStyle(Style.EMPTY.withFont(TAG_FONT).withColor(color).withoutShadow());
	}
}
