package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.Link;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BeltBlockEntity extends RotationBlockEntity {
	public static final int POWER_USED = 1;
	/** Blocks that a belt moves in a tick for each RPM: 2 blocks a second at the speed of a water wheel. */
	private static final double DISTANCE_PER_RPM = 0.1 / 16.0;
	private static final double MAX_DISTANCE = 0.5;

	public BeltBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BELT, pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == this.getBlockState().getValue(BeltBlock.FACING).getClockWise().getAxis();
	}

	@Override
	public List<Link> links() {
		List<Link> links = super.links();
		Direction facing = this.getBlockState().getValue(BeltBlock.FACING);
		// Only belts that run along the same line have a link like this.
		for (Direction side : List.of(facing, facing.getOpposite())) {
			links.add(new Link(this.worldPosition.relative(side), 1.0F, 0.0F, facing.getAxis()));
		}

		return links;
	}

	@Override
	public int powerUsed() {
		return POWER_USED;
	}

	void tick(Level level) {
		boolean moving = this.speed() != 0.0F;
		if (!level.isClientSide() && this.getBlockState().getValue(BeltBlock.MOVING) != moving) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(BeltBlock.MOVING, moving), Block.UPDATE_CLIENTS);
		}

		if (!moving) {
			return;
		}

		BlockPos pos = this.worldPosition;
		AABB above = new AABB(pos.getX(), pos.getY() + BeltBlock.HEIGHT - 0.05, pos.getZ(), pos.getX() + 1, pos.getY() + BeltBlock.HEIGHT + 0.3, pos.getZ() + 1);
		for (Entity entity : level.getEntities((Entity)null, above, entity -> this.carries(level, entity))) {
			this.carry(entity);
		}
	}

	private boolean carries(Level level, Entity entity) {
		// Each side only moves what it is in charge of.
		boolean inCharge = entity instanceof Player player ? player.isLocalPlayer() && !player.getAbilities().flying && !player.isShiftKeyDown() : !level.isClientSide();
		return inCharge && !entity.isSpectator() && !entity.isPassenger() && this.worldPosition.equals(BlockPos.containing(entity.getX(), entity.getY() + 0.1, entity.getZ()));
	}

	private void carry(Entity entity) {
		Direction facing = this.getBlockState().getValue(BeltBlock.FACING);
		double speed = Math.min(MAX_DISTANCE, Math.abs(this.speed()) * DISTANCE_PER_RPM);
		Vec3 movement = entity.getDeltaMovement();
		double along = movement.x * facing.getStepX() + movement.z * facing.getStepZ();
		Vec3 change = new Vec3(facing.getStepX(), 0.0, facing.getStepZ()).scale(Math.max(0.0, speed - along));
		if (entity instanceof ItemEntity) {
			// Items drift to the middle, so that they do not fall off at corners.
			Vec3 offCenter = entity.position().subtract(Vec3.atCenterOf(this.worldPosition));
			change = facing.getAxis() == Direction.Axis.X ? change.add(0.0, 0.0, -offCenter.z * 0.1 - movement.z) : change.add(-offCenter.x * 0.1 - movement.x, 0.0, 0.0);
		}

		entity.setDeltaMovement(movement.add(change));
	}
}
