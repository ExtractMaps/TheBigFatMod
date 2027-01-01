package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import com.extractmaps.bigfatmod.qol.client.worlds.WorldList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldSelectionList.class)
abstract class WorldSelectionListMixin implements WorldList {
	@Shadow
	@Nullable
	private List<LevelSummary> currentlyDisplayedLevels;
	@Shadow
	private String filter;
	@Unique
	private boolean bigfatmod$sortAgain;

	@Shadow
	protected abstract void fillLevels(String filter, List<LevelSummary> levels);

	@ModifyVariable(method = "fillLevels", at = @At("HEAD"), argsOnly = true)
	private List<LevelSummary> bigfatmod$favouritesFirst(List<LevelSummary> levels) {
		return FavouriteWorlds.sorted(levels);
	}

	@Override
	public void bigfatmod$sortAgain() {
		this.bigfatmod$sortAgain = true;
	}

	/** Not while a click is still being handled, because this replaces the row that was clicked. */
	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
	private void bigfatmod$sort(GuiGraphicsExtractor graphics, CallbackInfo callback) {
		if (this.bigfatmod$sortAgain && this.currentlyDisplayedLevels != null) {
			this.bigfatmod$sortAgain = false;
			this.fillLevels(this.filter, this.currentlyDisplayedLevels);
		}
	}
}
