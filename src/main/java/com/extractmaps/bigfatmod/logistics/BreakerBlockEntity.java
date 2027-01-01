package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Breaks the block in front and stores what it drops. It also picks up items that lie there. */
public class BreakerBlockEntity extends LogisticsBlockEntity {
	private static final int POWER_USE = 2;
	private static final int POWER_PER_BLOCK = 50;

	public BreakerBlockEntity(BlockPos pos, BlockState state) {
		super(Logistics.BREAKER, ModBlockEntities.BREAKER_PANEL, pos, state);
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
		if (!level.isLoaded(target)) {
			return false;
		}

		boolean worked = false;
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(target), entity -> entity.isAlive() && this.allows(ItemVariant.of(entity.getItem())))) {
			ItemStack stack = item.getItem().copy();
			int stored = store(network.stock(), List.of(stack), false);
			if (stored > 0) {
				stack.shrink(stored);
				item.setItem(stack);
				worked = true;
				if (stack.isEmpty()) {
					item.discard();
				}
			}
		}

		return this.breakBlock(level, network, target) || worked;
	}

	private boolean breakBlock(ServerLevel level, Network network, BlockPos target) {
		BlockState state = level.getBlockState(target);
		if (state.isAir() || !state.getFluidState().isEmpty() && state.getDestroySpeed(level, target) >= 100.0F || state.getDestroySpeed(level, target) < 0.0F) {
			return false;
		}

		ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
		tool.set(DataComponents.ENCHANTMENTS, this.components().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
		List<ItemStack> drops = Block.getDrops(state, level, target, level.getBlockEntity(target), null, tool).stream().filter(stack -> !stack.isEmpty()).toList();
		// Small crystals and young plants drop nothing, so they can keep growing.
		boolean wanted = !drops.isEmpty() && (this.allows(ItemVariant.of(state.getBlock())) || drops.stream().anyMatch(stack -> this.allows(ItemVariant.of(stack))));
		if (!wanted || store(network.stock(), drops, true) == 0 || !network.usePower(POWER_PER_BLOCK)) {
			return false;
		}

		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, target, Block.getId(state));
		level.setBlockAndUpdate(target, state.getFluidState().isEmpty() ? Blocks.AIR.defaultBlockState() : state.getFluidState().createLegacyBlock());
		return true;
	}

	/** @param all whether nothing should be stored if something has no room */
	private static int store(Stock stock, List<ItemStack> stacks, boolean all) {
		try (Transaction transaction = Transaction.openOuter()) {
			int stored = 0;
			for (ItemStack stack : stacks) {
				int moved = (int)stock.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				if (all && moved < stack.getCount()) {
					return 0;
				}

				stored += moved;
			}

			transaction.commit();
			return stored;
		}
	}
}
