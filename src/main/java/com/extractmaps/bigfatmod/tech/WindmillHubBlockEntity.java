package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class WindmillHubBlockEntity extends RotationBlockEntity {
	public static final float SPEED = 16.0F;
	public static final int POWER_PER_SAIL = 4;
	public static final int MAX_POWER = 128;
	public static final int MIN_SAILS = 4;
	/** How far from the hub a sail can be. */
	private static final int REACH = 8;
	private static final int CHECK_INTERVAL = 20;
	private static final Codec<List<BlockPos>> SAILS_CODEC = BlockPos.CODEC.listOf();

	/** The sails it turns, counted from the hub. Empty while the windmill stands still for want of sails or room. */
	private List<BlockPos> sails = List.of();
	private int found;
	private boolean blocked;

	public WindmillHubBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WINDMILL_HUB, pos, state);
	}

	public List<BlockPos> sails() {
		return this.sails;
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + this.worldPosition.asLong()) % CHECK_INTERVAL != 0) {
			return;
		}

		Direction.Axis axis = this.getBlockState().getValue(WindmillHubBlock.AXIS);
		Direction side = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
		if (!level.hasChunksAt(this.worldPosition.offset(-REACH - 1, 0, -REACH - 1), this.worldPosition.offset(REACH + 1, 0, REACH + 1))) {
			// Part of the windmill is outside the loaded world, so it keeps doing what it did.
			return;
		}

		List<BlockPos> connected = this.findSails(level, axis, side);
		this.found = connected.size();
		this.blocked = this.found >= MIN_SAILS && this.somethingInTheWay(level, connected, side);
		this.attach(level, this.found >= MIN_SAILS && !this.blocked ? connected : List.of());
	}

	private List<BlockPos> findSails(ServerLevel level, Direction.Axis axis, Direction side) {
		Set<BlockPos> seen = new LinkedHashSet<>();
		List<BlockPos> queue = new ArrayList<>(List.of(BlockPos.ZERO));
		for (int i = 0; i < queue.size(); i++) {
			for (Direction step : List.of(Direction.UP, Direction.DOWN, side, side.getOpposite())) {
				BlockPos offset = queue.get(i).relative(step);
				if (offset.distSqr(BlockPos.ZERO) > REACH * REACH || seen.contains(offset) || offset.equals(BlockPos.ZERO)) {
					continue;
				}

				BlockState state = level.getBlockState(this.worldPosition.offset(offset));
				boolean free = state.getBlock() instanceof WindmillSailBlock
					&& state.getValue(WindmillSailBlock.AXIS) == axis
					&& (!state.getValue(WindmillSailBlock.ATTACHED) || this.sails.contains(offset));
				if (free) {
					seen.add(offset);
					queue.add(offset);
				}
			}
		}

		return List.copyOf(seen);
	}

	/** Looks for blocks inside the circle that the outermost sail draws. */
	private boolean somethingInTheWay(ServerLevel level, List<BlockPos> connected, Direction side) {
		double reach = 0.0;
		for (BlockPos sail : connected) {
			reach = Math.max(reach, Math.sqrt(sail.distSqr(BlockPos.ZERO)));
		}

		int range = (int)reach;
		for (int up = -range; up <= range; up++) {
			for (int across = -range; across <= range; across++) {
				BlockPos offset = BlockPos.ZERO.above(up).relative(side, across);
				if (offset.distSqr(BlockPos.ZERO) > reach * reach || offset.equals(BlockPos.ZERO) || connected.contains(offset)) {
					continue;
				}

				BlockPos pos = this.worldPosition.offset(offset);
				if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
					return true;
				}
			}
		}

		return false;
	}

	private void attach(ServerLevel level, List<BlockPos> next) {
		if (next.equals(this.sails)) {
			return;
		}

		List<BlockPos> before = this.sails;
		this.sails = next;
		before.stream().filter(sail -> !next.contains(sail)).forEach(sail -> setAttached(level, this.worldPosition.offset(sail), false));
		next.forEach(sail -> setAttached(level, this.worldPosition.offset(sail), true));
		this.setChanged();
		level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		this.updateNetwork();
	}

	private static void setAttached(ServerLevel level, BlockPos pos, boolean attached) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof WindmillSailBlock && state.getValue(WindmillSailBlock.ATTACHED) != attached) {
			level.setBlock(pos, state.setValue(WindmillSailBlock.ATTACHED, attached), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level instanceof ServerLevel serverLevel) {
			this.attach(serverLevel, List.of());
		}
	}

	@Override
	public Component status() {
		if (this.blocked) {
			return Component.translatable("message.bigfatmod.windmill.blocked");
		} else if (this.sails.isEmpty()) {
			return Component.translatable("message.bigfatmod.windmill.sails", this.found, MIN_SAILS);
		}

		return super.status();
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == this.getBlockState().getValue(WindmillHubBlock.AXIS);
	}

	@Override
	public float drivenSpeed() {
		return this.sails.isEmpty() ? 0.0F : SPEED;
	}

	@Override
	public int powerProvided() {
		return Math.min(this.sails.size() * POWER_PER_SAIL, MAX_POWER);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.sails = input.read("sails", SAILS_CODEC).orElse(List.of());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("sails", SAILS_CODEC, this.sails);
	}
}
