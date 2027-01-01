package com.extractmaps.bigfatmod.rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * A place where rotation passes from one block to another. Both blocks have to list it, each from its own side.
 *
 * @param ratio how many times as fast the other block turns; negative when it turns the other way
 * @param shift degrees added to the other block's angle, so that teeth fall between teeth
 * @param mesh  the axis of two cogs that touch with their teeth, or null where a shaft simply continues
 */
public record Link(BlockPos pos, float ratio, float shift, Direction.@Nullable Axis mesh) {
	boolean matches(BlockPos from, Link back) {
		return back.pos.equals(from) && back.mesh == this.mesh && Math.abs(back.ratio * this.ratio - 1.0F) < 1.0E-4F;
	}
}
