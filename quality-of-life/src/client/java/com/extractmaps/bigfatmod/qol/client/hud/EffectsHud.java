package com.extractmaps.bigfatmod.qol.client.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;

/** The effects on the player with their names and the time that is left, in place of the plain icons of the game. */
public final class EffectsHud implements HudPart.Content {
	private static final int LINE = 18;
	/** The time turns yellow for the last ten seconds. */
	private static final int NEARLY_OVER = 200;
	private final List<MobEffectInstance> effects = new ArrayList<>();
	private int width;

	@Override
	public int[] measure(Minecraft client, boolean example) {
		this.effects.clear();
		for (MobEffectInstance effect : client.player.getActiveEffects()) {
			if (effect.showIcon()) {
				this.effects.add(effect);
			}
		}
		this.effects.sort(Collections.reverseOrder());
		if (this.effects.isEmpty() && example) {
			this.effects.add(new MobEffectInstance(MobEffects.SPEED, 1680, 1));
			this.effects.add(new MobEffectInstance(MobEffects.REGENERATION, 760));
		}
		// The inventory shows them itself.
		if (this.effects.isEmpty() || !example && client.gui.screen() != null && client.gui.screen().showsActiveEffects()) {
			return null;
		}
		this.width = 0;
		for (MobEffectInstance effect : this.effects) {
			this.width = Math.max(this.width, (int)((client.font.width(name(effect)) + client.font.width(time(client, effect))) * Small.SCALE) + 31);
		}
		return new int[] {this.width, this.effects.size() * LINE - 2};
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		for (int i = 0; i < this.effects.size(); i++) {
			MobEffectInstance effect = this.effects.get(i);
			int y = i * LINE;
			graphics.fill(0, y, this.width, y + LINE - 2, 0x80000000);
			graphics.blitSprite(GuiPipeline.TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), 2, y + 1, 14, 14);
			boolean harmful = !((MobEffect)effect.getEffect().value()).isBeneficial();
			Small.text(graphics, client.font, name(effect), 19, y + 5, harmful ? 0xFFFF9A88 : Small.WHITE, 0);
			Small.text(graphics, client.font, time(client, effect), this.width - 4, y + 5, effect.endsWithin(NEARLY_OVER) ? Small.YELLOW : 0xFFC0C4C8, 1);
		}
	}

	private static Component name(MobEffectInstance effect) {
		Component name = ((MobEffect)effect.getEffect().value()).getDisplayName();
		int level = effect.getAmplifier() + 1;
		return level < 2 || level > 10 ? name : name.copy().append(" ").append(Component.translatable("enchantment.level." + level));
	}

	private static Component time(Minecraft client, MobEffectInstance effect) {
		return MobEffectUtil.formatDuration(effect, 1, client.level.tickRateManager().tickrate());
	}
}
