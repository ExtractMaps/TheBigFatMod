package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.Link;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class CogBlockEntity extends RotationBlockEntity {
	/** A small cog has 8 teeth and a large one 16. */
	private static final float HALF_SMALL_TOOTH = 22.5F;
	private static final float HALF_LARGE_TOOTH = 11.25F;

	public CogBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.COG, pos, state);
	}

	private boolean isLarge() {
		return ((CogBlock)this.getBlockState().getBlock()).isLarge();
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == this.getBlockState().getValue(ShaftBlock.AXIS);
	}

	@Override
	public List<Link> links() {
		List<Link> links = super.links();
		Direction.Axis axis = this.getBlockState().getValue(ShaftBlock.AXIS);
		Direction a = Direction.fromAxisAndDirection(axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X, Direction.AxisDirection.POSITIVE);
		Direction b = Direction.fromAxisAndDirection(axis == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z, Direction.AxisDirection.POSITIVE);
		for (int i = -1; i <= 1; i++) {
			for (int j = -1; j <= 1; j++) {
				BlockPos pos = this.worldPosition.relative(a, i).relative(b, j);
				if (i != 0 && j != 0) {
					links.add(this.isLarge() ? new Link(pos, -2.0F, HALF_SMALL_TOOTH, axis) : new Link(pos, -0.5F, HALF_LARGE_TOOTH, axis));
				} else if (i != j && !this.isLarge()) {
					links.add(new Link(pos, -1.0F, HALF_SMALL_TOOTH, axis));
				}
			}
		}

		return links;
	}
}
