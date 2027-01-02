package com.extractmaps.bigfatmod.qol.waystone;

import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Only there to show the name of the waystone in the look-at panel. {@link Waystones} keeps the names. */
public class WaystoneBlockEntity extends BlockEntity {
	public WaystoneBlockEntity(BlockPos pos, BlockState state) {
		super(QolBlocks.WAYSTONE_ENTITY, pos, state);
	}

	@Nullable
	public Component status() {
		return this.level instanceof ServerLevel level ? Component.literal(Waystones.get(level).name(GlobalPos.of(level.dimension(), this.worldPosition))) : null;
	}
}
