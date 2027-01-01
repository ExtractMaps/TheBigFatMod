package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

public class HatchBlockEntity extends BlockEntity {
	private static final int INTERVAL = 8;
	private static final int ITEMS_AT_ONCE = 4;
	/** An open end is left alone while this many stacks lie there, so that they never pile up. */
	private static final int MAX_WAITING = 2;

	public HatchBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HATCH, pos, state);
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0 || level.hasNeighborSignal(this.worldPosition)) {
			return;
		}

		Direction facing = this.getBlockState().getValue(HatchBlock.FACING);
		BlockPos front = this.worldPosition.relative(facing);
		BlockPos back = this.worldPosition.relative(facing.getOpposite());
		if (!level.isLoaded(front) || !level.isLoaded(back)) {
			return;
		}

		Storage<ItemVariant> from = ItemStorage.SIDED.find(level, back, facing);
		Storage<ItemVariant> to = ItemStorage.SIDED.find(level, front, facing.getOpposite());
		if (from != null && to != null) {
			StorageUtil.move(from, to, variant -> true, ITEMS_AT_ONCE, null);
		} else if (from != null) {
			this.putDown(level, front, from);
		} else if (to != null) {
			pickUp(level, back, to);
		}
	}

	private static void pickUp(ServerLevel level, BlockPos back, @Nullable Storage<ItemVariant> to) {
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(back))) {
			ItemStack stack = item.getItem();
			try (Transaction transaction = Transaction.openOuter()) {
				int moved = (int)to.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				if (moved > 0) {
					transaction.commit();
					item.setItem(stack.copyWithCount(stack.getCount() - moved));
					if (item.getItem().isEmpty()) {
						item.discard();
					}

					return;
				}
			}
		}
	}

	/** Lays items on the belt in front, or on the ground. */
	private void putDown(ServerLevel level, BlockPos front, Storage<ItemVariant> from) {
		BlockState state = level.getBlockState(front);
		boolean open = state.getBlock() instanceof BeltBlock || state.getCollisionShape(level, front).isEmpty();
		if (!open || level.getEntitiesOfClass(ItemEntity.class, new AABB(front)).size() >= MAX_WAITING) {
			return;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			ResourceAmount<ItemVariant> taken = StorageUtil.extractAny(from, ITEMS_AT_ONCE, transaction);
			if (taken != null && taken.amount() > 0) {
				ItemStack stack = taken.resource().toStack((int)taken.amount());
				ItemEntity item = new ItemEntity(level, front.getX() + 0.5, front.getY() + BeltBlock.HEIGHT + 0.02, front.getZ() + 0.5, stack, 0.0, 0.0, 0.0);
				item.setDefaultPickUpDelay();
				level.addFreshEntity(item);
				transaction.commit();
			}
		}
	}
}
