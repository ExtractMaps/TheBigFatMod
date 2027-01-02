package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import com.extractmaps.bigfatmod.qol.client.worlds.WorldList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldSelectionList.WorldListEntry.class)
abstract class WorldListEntryMixin extends WorldSelectionList.Entry {
	@Shadow
	@Final
	private WorldSelectionList list;
	@Shadow
	@Final
	private LevelSummary summary;

	@Unique
	private int bigfatmod$starX() {
		return this.getContentRight() - FavouriteWorlds.STAR - 2;
	}

	/** Leaves room for the star after the name. */
	@ModifyArg(
		method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/StringWidget;setMaxWidth(I)Lnet/minecraft/client/gui/components/StringWidget;", ordinal = 0)
	)
	private int bigfatmod$shorterName(int width) {
		return Setting.FAVOURITE_WORLDS.isOn() ? width - FavouriteWorlds.STAR - 4 : width;
	}

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void bigfatmod$star(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo callback) {
		if (Setting.FAVOURITE_WORLDS.isOn()) {
			FavouriteWorlds.drawStar(graphics, this.bigfatmod$starX(), this.getContentY() + 1, this.summary.getLevelId(), hovered);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$clickStar(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callback) {
		if (Setting.FAVOURITE_WORLDS.isOn() && event.isLeftMouse() && FavouriteWorlds.isOver(this.bigfatmod$starX(), this.getContentY() + 1, event.x(), event.y())) {
			AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
			FavouriteWorlds.toggle(this.summary.getLevelId());
			((WorldList)this.list).bigfatmod$sortAgain();
			callback.setReturnValue(true);
		}
	}
}
