package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkPart;
import com.extractmaps.bigfatmod.network.PanelBlock;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A device whose front works on the block there, and whose back joins the network. */
public class ArmBlock extends PanelBlock {
	private final VoxelShape[] shapes = new VoxelShape[Direction.values().length];

	/**
	 * @param inset how many pixels thinner than a block it is on every side
	 * @param length from its back
	 */
	public ArmBlock(BiFunction<BlockPos, BlockState, NetworkDevice> entity, int inset, int length, BlockBehaviour.Properties properties) {
		super(entity, properties);
		int a = inset;
		int b = 16 - inset;
		int c = 16 - length;
		this.shapes[Direction.UP.ordinal()] = Block.box(a, 0, a, b, length, b);
		this.shapes[Direction.DOWN.ordinal()] = Block.box(a, c, a, b, 16, b);
		this.shapes[Direction.NORTH.ordinal()] = Block.box(a, a, c, b, b, 16);
		this.shapes[Direction.SOUTH.ordinal()] = Block.box(a, a, 0, b, b, length);
		this.shapes[Direction.WEST.ordinal()] = Block.box(c, a, a, 16, b, b);
		this.shapes[Direction.EAST.ordinal()] = Block.box(0, a, a, length, b, b);
	}

	/** Away from a cable it was put on, and towards anything else. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		Block clicked = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite())).getBlock();
		boolean onNetwork = clicked instanceof CableBlock || clicked instanceof NetworkPart;
		return this.defaultBlockState().setValue(FACING, onNetwork ? face : face.getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.shapes[state.getValue(FACING).ordinal()];
	}
}
