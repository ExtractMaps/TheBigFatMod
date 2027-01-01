package com.extractmaps.bigfatmod.qol.world;

import java.util.List;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A right click on a ripe crop harvests it and plants it again with one of its own seeds. */
public final class EasyHarvest {
	private EasyHarvest() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register(EasyHarvest::use);
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		// The game rule is only known to the server, which also swings the hand.
		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer) || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		BlockState ripe = level.getBlockState(pos);
		BlockState planted = replanted(ripe);
		if (planted == null || player.isSpectator() || player.isSecondaryUseActive() || !WorldRules.isOn(serverLevel, WorldRules.EASY_HARVEST)) {
			return InteractionResult.PASS;
		}
		return harvest(serverLevel, serverPlayer, pos, ripe, planted) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}

	/** The crop right after planting, or null if it isn't ripe or isn't a crop. */
	@Nullable
	static BlockState replanted(BlockState state) {
		if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
			return crop.getStateForAge(0);
		}
		if (state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE) {
			return state.setValue(NetherWartBlock.AGE, 0);
		}
		if (state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE) {
			return state.setValue(CocoaBlock.AGE, 0);
		}
		return null;
	}

	private static boolean harvest(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState ripe, BlockState planted) {
		// Protected land stays protected.
		if (!player.mayBuild() || !level.mayInteract(player, pos) || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, ripe, null)) {
			return false;
		}

		List<ItemStack> drops = Block.getDrops(ripe, level, pos, null, player, player.getMainHandItem());
		ItemStack seed = ripe.getCloneItemStack(level, pos, false);
		boolean hasSeed = false;
		for (ItemStack drop : drops) {
			if (drop.is(seed.getItem())) {
				drop.shrink(1);
				hasSeed = true;
				break;
			}
		}

		level.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(ripe));
		level.setBlock(pos, hasSeed ? planted : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		for (ItemStack drop : drops) {
			if (!drop.isEmpty()) {
				Block.popResource(level, pos, drop);
			}
		}
		player.awardStat(Stats.BLOCK_MINED.get(ripe.getBlock()));
		player.causeFoodExhaustion(0.005F);
		return true;
	}
}
