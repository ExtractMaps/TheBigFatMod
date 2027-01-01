package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.advancements.AdvancementsSize;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AdvancementTab.class)
abstract class AdvancementTabMixin {
	@ModifyConstant(
		method = {"tick", "extractContents", "extractTooltips", "scroll", "canScrollHorizontally"}, constant = @Constant(intValue = 234)
	)
	private int bigfatmod$insideWidth(int normal) {
		return AdvancementsSize.insideWidth();
	}

	@ModifyConstant(method = {"tick", "extractContents", "extractTooltips", "scroll", "canScrollVertically"}, constant = @Constant(intValue = 113))
	private int bigfatmod$insideHeight(int normal) {
		return AdvancementsSize.insideHeight();
	}

	@ModifyConstant(method = "centerIfNeeded", constant = @Constant(intValue = 117))
	private int bigfatmod$middleX(int normal) {
		return AdvancementsSize.insideWidth() / 2;
	}

	@ModifyConstant(method = "centerIfNeeded", constant = @Constant(intValue = 56))
	private int bigfatmod$middleY(int normal) {
		return AdvancementsSize.insideHeight() / 2;
	}

	/** How many pieces of the background are needed next to each other. */
	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 15))
	private int bigfatmod$columns(int normal) {
		return AdvancementsSize.insideWidth() / 16 + 1;
	}

	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 8))
	private int bigfatmod$rows(int normal) {
		return AdvancementsSize.insideHeight() / 16 + 1;
	}
}
