package com.extractmaps.bigfatmod.world.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Leaves that go from green to blossom to ripe fruit. Picking the fruit starts the cycle again. */
public class FruitLeavesBlock extends TintedParticleLeavesBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
	public static final int RIPE = 2;
	/** On average a stage takes about 20 minutes. */
	private static final int GROW_CHANCE = 18;
	private final Supplier<Item> fruit;

	public FruitLeavesBlock(Supplier<Item> fruit, BlockBehaviour.Properties properties) {
		super(0.01F, properties);
		this.fruit = fruit;
		registerDefaultState(defaultBlockState().setValue(AGE, 0));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(AGE) < RIPE || super.isRandomlyTicking(state);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (decaying(state)) {
			super.randomTick(state, level, pos, random);
		} else if (state.getValue(AGE) < RIPE && random.nextInt(GROW_CHANCE) == 0) {
			level.setBlock(pos, state.cycle(AGE), 2);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (state.getValue(AGE) != RIPE) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}

		if (!level.isClientSide()) {
			popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(fruit.get(), 1 + level.getRandom().nextInt(2)));
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F);
			BlockState picked = state.setValue(AGE, 0);
			level.setBlock(pos, picked, 2);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AGE);
	}
}
