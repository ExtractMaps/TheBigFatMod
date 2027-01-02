package com.extractmaps.bigfatmod.qol.client.tooltip;

import com.extractmaps.bigfatmod.qol.client.Choice;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.hud.Small;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How many uses a tool, a weapon or a piece of armour has left, in numbers and as a bar. */
public record DurabilityBar(int left, int most) implements TooltipComponent {
	private static final Component LABEL = Component.translatable("tooltip.bigfatmod.durability");
	private static final int GRAY = 0xFFA8B0B8;
	private static final int NARROWEST = 70;
	private static final int GAP = 12;
	private static final int BAR = 4;

	public static void init() {
		ClientTooltipComponentCallback.EVENT.register(component -> component instanceof DurabilityBar bar ? new Picture(bar) : null);
	}

	@Nullable
	public static DurabilityBar of(ItemStack stack) {
		return Setting.DURABILITY.isOn() && stack.isDamageableItem() ? new DurabilityBar(stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()) : null;
	}

	private record Picture(DurabilityBar bar) implements ClientTooltipComponent {
		private static boolean hasNumbers() {
			return !Choice.DURABILITY_STYLE.is("bar");
		}

		private static boolean hasBar() {
			return !Choice.DURABILITY_STYLE.is("numbers");
		}

		private String numbers() {
			return this.bar.left + " / " + this.bar.most;
		}

		@Override
		public int getWidth(Font font) {
			return hasNumbers() ? font.width(LABEL) + GAP + font.width(this.numbers()) : NARROWEST;
		}

		@Override
		public int getHeight(Font font) {
			return (hasNumbers() ? 10 : 0) + (hasBar() ? BAR + 3 : 0) + 1;
		}

		@Override
		public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
			float part = (float)this.bar.left / this.bar.most;
			int color = Small.leftColor(part);
			int top = y;
			if (hasNumbers()) {
				graphics.text(font, LABEL, x, top, GRAY);
				graphics.text(font, this.numbers(), x + width - font.width(this.numbers()), top, color);
				top += 11;
			}
			if (hasBar()) {
				graphics.fill(x, top, x + width, top + BAR, 0xFF000000);
				graphics.fill(x + 1, top + 1, x + width - 1, top + BAR - 1, 0xFF3A3F45);
				graphics.fill(x + 1, top + 1, x + 1 + Math.round((width - 2) * part), top + BAR - 1, color);
			}
		}
	}
}
