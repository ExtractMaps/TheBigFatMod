package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps the words on tags searchable, such as "sharpness iv" or "legendary". */
@Mixin(SessionSearchTrees.class)
abstract class SessionSearchTreesMixin {
	@ModifyReturnValue(method = "getTooltipLines", at = @At("RETURN"))
	private static Stream<String> bigfatmod$plainWords(Stream<String> lines) {
		return lines.map(Tooltips::plain);
	}
}
