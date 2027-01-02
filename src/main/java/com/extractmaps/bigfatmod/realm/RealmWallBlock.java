package com.extractmaps.bigfatmod.realm;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** What a pocket realm is made of. Nothing breaks it. */
public class RealmWallBlock extends Block {
	public static final int COLORS = 7;
	public static final int[] LIGHTS = {0, 4, 8, 12, 15};
	public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, COLORS - 1);
	public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, LIGHTS.length - 1);

	public RealmWallBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(COLOR, 0).setValue(LIGHT, LIGHTS.length - 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COLOR, LIGHT);
	}
}
