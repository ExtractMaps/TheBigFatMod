package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.network.NetworkBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** One block of a mainframe. A solid box of them, with at least one memory, works as one computer. */
public class MainframeBlock extends NetworkBlock {
	/** Whether it is part of a finished box. */
	public static final BooleanProperty FORMED = BooleanProperty.create("formed");
	private final int memory;
	private final int processors;

	/** @param memory how many crafts and parts of crafts fit into it */
	public MainframeBlock(int memory, int processors, BlockBehaviour.Properties properties) {
		super(MainframeBlockEntity::new, properties);
		this.memory = memory;
		this.processors = processors;
		this.registerDefaultState(this.defaultBlockState().setValue(FORMED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FORMED);
	}

	public int memory() {
		return this.memory;
	}

	public int processors() {
		return this.processors;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MainframeBlockEntity mainframe) {
			if (mainframe.main() == null) {
				player.sendOverlayMessage(Component.translatable("message.bigfatmod.mainframe.unfinished"));
			} else {
				player.openMenu(mainframe.main());
			}
		}

		return InteractionResult.SUCCESS;
	}
}
