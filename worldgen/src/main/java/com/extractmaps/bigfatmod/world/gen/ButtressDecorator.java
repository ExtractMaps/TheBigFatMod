package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldGenTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** Big roots that lean against the foot of a tall trunk. */
public class ButtressDecorator extends TreeDecorator {
	public static final MapCodec<ButtressDecorator> CODEC = BlockState.FULL_CODEC.fieldOf("root").xmap(ButtressDecorator::new, d -> d.root);
	private final BlockState root;

	public ButtressDecorator(BlockState root) {
		this.root = root;
	}

	@Override
	protected TreeDecoratorType<?> type() {
		return WorldGenTypes.BUTTRESS;
	}

	@Override
	public void place(Context context) {
		if (context.logs().isEmpty()) {
			return;
		}

		BlockPos foot = context.logs().getFirst();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			int high = 1 + context.random().nextInt(4);
			for (int away = 1; high > 0 && away <= 3; away++, high -= 2) {
				BlockPos column = foot.relative(side, away);
				for (int y = -3; y < high; y++) {
					if (context.isAir(column.above(y)) || y >= 0 && context.leaves().contains(column.above(y))) {
						context.setBlock(column.above(y), root);
					}
				}
			}
		}
	}
}
