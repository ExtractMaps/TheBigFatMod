package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Smelts, melts and lights blocks, or freezes them. */
public class HeatToolItem extends PoweredItem implements BlockTool {
	private static final Map<Block, Block> MELTS = Map.of(
		Blocks.ICE, Blocks.WATER, Blocks.PACKED_ICE, Blocks.ICE, Blocks.BLUE_ICE, Blocks.PACKED_ICE, Blocks.SNOW, Blocks.AIR, Blocks.SNOW_BLOCK, Blocks.WATER, Blocks.POWDER_SNOW, Blocks.WATER,
		Blocks.OBSIDIAN, Blocks.LAVA
	);
	private static final Map<Block, Block> FREEZES = Map.of(
		Blocks.WATER, Blocks.ICE, Blocks.LAVA, Blocks.OBSIDIAN, Blocks.ICE, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.MAGMA_BLOCK, Blocks.NETHERRACK
	);

	public HeatToolItem(Item.Properties properties) {
		super(100_000, 500, properties);
	}

	private static boolean isCold(ItemStack stack) {
		return stack.getOrDefault(ModComponents.COLD, false);
	}

	/** Water and lava count too, as long as they don't just flow past. */
	private static BlockHitResult aim(Level level, Player player) {
		return getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		return !player.isShiftKeyDown();
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		BlockHitResult aimed = aim(player.level(), player);
		this.change(player, stack, aimed.getType() == HitResult.Type.MISS ? hit : aimed);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			if (player instanceof ServerPlayer serverPlayer) {
				stack.set(ModComponents.COLD, !isCold(stack));
				serverPlayer.sendOverlayMessage(mode(stack));
			}
			return InteractionResult.SUCCESS;
		}
		BlockHitResult hit = aim(level, player);
		if (hit.getType() == HitResult.Type.MISS) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer && level.mayInteract(player, hit.getBlockPos()) && player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack)) {
			this.change(serverPlayer, stack, hit);
		}
		return InteractionResult.SUCCESS;
	}

	public void change(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		if (!this.hasPower(player, stack)) {
			this.takePower(player, stack);
			return;
		}
		ServerLevel level = player.level();
		boolean cold = isCold(stack);
		BlockPos pos = hit.getBlockPos();
		BlockPos changed = (cold ? cool(level, pos) : heat(level, pos, player)) ? pos : null;
		if (changed == null) {
			changed = cover(level, pos.relative(hit.getDirection()), cold);
		}
		if (changed != null && this.takePower(player, stack)) {
			level.sendParticles(cold ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, changed.getX() + 0.5, changed.getY() + 0.6, changed.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
			level.playSound(null, changed, cold ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
			Steps.finish(player, "far_end/heat_tool");
		}
	}

	private static boolean heat(ServerLevel level, BlockPos pos, ServerPlayer player) {
		BlockState state = level.getBlockState(pos);
		Block melted = MELTS.get(state.getBlock());
		if (melted != null) {
			return level.setBlockAndUpdate(pos, melted.defaultBlockState());
		} else if (state.getBlock() instanceof TntBlock) {
			return TntBlock.prime(level, pos, player, ItemStack.EMPTY) && level.removeBlock(pos, false);
		} else if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT) && !state.hasBlockEntity()
			|| state.is(net.minecraft.tags.BlockTags.CAMPFIRES) && !state.getValue(BlockStateProperties.LIT)) {
			return state.getOptionalValue(BlockStateProperties.WATERLOGGED).orElse(false) ? false : level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, true));
		} else if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0) {
			return false;
		}
		ItemStack result = smelted(level, new ItemStack(state.getBlock()));
		if (result.isEmpty()) {
			return false;
		}
		if (result.getItem() instanceof BlockItem item) {
			return level.setBlockAndUpdate(pos, item.getBlock().withPropertiesOf(state));
		}
		level.removeBlock(pos, false);
		Block.popResource(level, pos, result);
		return true;
	}

	private static ItemStack smelted(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static boolean cool(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof LiquidBlock && !state.getFluidState().isSource()) {
			return false;
		}
		if (state.getBlock() instanceof BaseFireBlock) {
			return level.removeBlock(pos, false);
		}
		Block frozen = FREEZES.get(state.getBlock());
		return frozen != null && level.setBlockAndUpdate(pos, frozen.defaultBlockState());
	}

	/** Fire or snow next to a block that doesn't change itself. */
	private static @Nullable BlockPos cover(ServerLevel level, BlockPos pos, boolean cold) {
		BlockState state = level.getBlockState(pos);
		if (cold && state.getBlock() instanceof BaseFireBlock) {
			level.removeBlock(pos, false);
			return pos;
		} else if (!state.isAir()) {
			return null;
		}
		BlockState made = cold ? Blocks.SNOW.defaultBlockState() : BaseFireBlock.getState(level, pos);
		if (!made.canSurvive(level, pos)) {
			return null;
		}
		level.setBlockAndUpdate(pos, made);
		return pos;
	}

	private static Component mode(ItemStack stack) {
		return Component.translatable("item.bigfatmod.heat_tool." + (isCold(stack) ? "cold" : "heat"));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		builder.accept(mode(stack));
		super.appendHoverText(stack, context, display, builder, flag);
	}
}
