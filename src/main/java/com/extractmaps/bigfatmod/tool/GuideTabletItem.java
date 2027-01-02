package com.extractmaps.bigfatmod.tool;

import net.minecraft.util.Prediction;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** The manual. Used on one of our blocks, it opens at that block. */
public class GuideTabletItem extends Item implements BlockTool {
	private static final String STEP = "power/guide";
	/** Set on the player's side. Gets the name of a block, or null for the start. */
	public static Consumer<@Nullable String> open = page -> {
	};

	public GuideTabletItem(Item.Properties properties) {
		super(properties);
	}

	/** Everyone gets one the first time they join. */
	public static void init() {
		ServerPlayerEvents.JOIN.register(player -> {
			if (!Steps.isFinished(player, STEP)) {
				player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.GUIDE_TABLET), Prediction.SERVER_ONLY);
				Steps.finish(player, STEP);
			}
		});
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock());
		if (!id.getNamespace().equals(BigFatMod.MOD_ID)) {
			return false;
		}
		if (level.isClientSide()) {
			open.accept(id.getPath());
		}
		return true;
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			open.accept(null);
		}
		return InteractionResult.SUCCESS;
	}
}
