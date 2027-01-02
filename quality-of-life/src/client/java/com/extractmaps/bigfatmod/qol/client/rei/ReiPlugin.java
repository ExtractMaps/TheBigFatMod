package com.extractmaps.bigfatmod.qol.client.rei;

import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import me.shedaniel.rei.api.client.entry.renderer.EntryRendererRegistry;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;

/** Gives the items in Roughly Enough Items our frames. Only that mod loads this class, so players do not need to have it. */
public class ReiPlugin implements REIClientPlugin {
	@Override
	public void registerEntryRenderers(EntryRendererRegistry registry) {
		registry.transformTooltip(
			VanillaEntryTypes.ITEM,
			(stack, mouse, tooltip) -> tooltip == null ? null : tooltip.withTooltipStyle(Tooltips.style(tooltip.getTooltipStyle(), stack.getValue()))
		);
	}
}
