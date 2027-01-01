package com.extractmaps.bigfatmod.steam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.network.chat.Component;

/** Part of a boiler: a solid box of these, 3 by 3 and 2 to 5 tall. */
public class BoilerCasingBlock extends StationBlock {
	/** Where in a finished boiler this block is. */
	public enum Part implements StringRepresentable {
		LOOSE("loose"),
		BOTTOM("bottom"),
		MIDDLE("middle"),
		TOP("top");

		private final String name;

		Part(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

	public BoilerCasingBlock(BlockBehaviour.Properties properties) {
		super(BoilerCasingBlockEntity::new, Shapes.block(), properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(PART, Part.LOOSE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PART);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this) && level instanceof ServerLevel serverLevel) {
			BoilerCasingBlockEntity.reform(serverLevel, pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		for (Direction side : Direction.values()) {
			if (level.getBlockState(pos.relative(side)).is(this)) {
				BoilerCasingBlockEntity.reform(level, pos.relative(side));
			}
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (state.getValue(PART) == Part.LOOSE) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("message.bigfatmod.boiler.loose"));
			}

			return InteractionResult.SUCCESS;
		}

		return super.useWithoutItem(state, level, pos, player, hitResult);
	}
}
