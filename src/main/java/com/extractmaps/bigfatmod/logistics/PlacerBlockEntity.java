package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Places blocks out of the network in front of it, or drops items there. */
public class PlacerBlockEntity extends LogisticsBlockEntity {
	public static final int DROPS = 1;
	private static final int POWER_USE = 2;
	private static final int POWER_PER_BLOCK = 20;
	/** It waits while this many stacks lie in front of it. */
	private static final int MAX_DROPPED = 4;

	private int next;

	public PlacerBlockEntity(BlockPos pos, BlockState state) {
		super(Logistics.PLACER, ModBlockEntities.PLACER_PANEL, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected int workInterval() {
		return INTERVAL >> this.cards.count(Card.SPEED);
	}

	@Override
	protected boolean work(ServerLevel level, Network network) {
		BlockPos target = this.target();
		boolean drops = this.option == DROPS;
		if (!level.isLoaded(target)
			|| (drops ? level.getEntitiesOfClass(ItemEntity.class, new AABB(target)).size() >= MAX_DROPPED : !level.getBlockState(target).canBeReplaced())) {
			return false;
		}

		List<TransferVariant<?>> wanted = this.listed();
		for (int i = 0; i < wanted.size(); i++) {
			if (!(wanted.get((this.next + i) % wanted.size()) instanceof ItemVariant item) || !drops && !(item.getItem() instanceof BlockItem)) {
				continue;
			} else if (network.stock().amount(item) == 0) {
				if (this.cards.has(Card.CRAFTING)) {
					network.crafting().keepMaking(level, item, 1);
				}

				continue;
			}

			if (!network.usePower(POWER_PER_BLOCK)) {
				return false;
			} else if (drops) {
				this.drop(level, target, item.toStack());
			} else if (!((BlockItem)item.getItem()).place(new DirectionalPlaceContext(level, target, this.front(), item.toStack(), this.front().getOpposite())).consumesAction()) {
				continue;
			}

			try (Transaction transaction = Transaction.openOuter()) {
				network.stock().extract(item, 1, transaction);
				transaction.commit();
			}

			this.next = (this.next + i + 1) % wanted.size();
			return true;
		}

		return false;
	}

	private void drop(ServerLevel level, BlockPos target, ItemStack stack) {
		Vec3 middle = Vec3.atCenterOf(target);
		ItemEntity item = new ItemEntity(level, middle.x, middle.y - 0.2, middle.z, stack);
		item.setDeltaMovement(Vec3.ZERO);
		item.setDefaultPickUpDelay();
		level.addFreshEntity(item);
	}
}
