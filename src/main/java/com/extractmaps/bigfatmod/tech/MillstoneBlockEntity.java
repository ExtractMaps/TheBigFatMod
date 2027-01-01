package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.milling.MillingRecipe;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class MillstoneBlockEntity extends RotationBlockEntity implements WorldlyContainer {
	public static final int INPUT = 0;
	public static final int OUTPUT = 1;
	public static final int POWER_USED = 8;
	private static final int[] INPUT_SLOTS = {INPUT};
	private static final int[] OUTPUT_SLOTS = {OUTPUT};
	private static final int EFFECT_INTERVAL = 8;

	private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
	private final RecipeManager.CachedCheck<SingleRecipeInput, MillingRecipe> recipes = RecipeManager.createCheck(ModRecipes.MILLING);
	/** In ticks at hand crank speed. */
	private float progress;

	public MillstoneBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MILLSTONE, pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == Direction.Axis.Y;
	}

	@Override
	public int powerUsed() {
		return POWER_USED;
	}

	void serverTick(ServerLevel level) {
		ItemStack input = this.items.get(INPUT);
		if (this.speed() == 0.0F || input.isEmpty()) {
			return;
		}

		MillingRecipe recipe = this.recipeFor(level, input);
		if (recipe == null) {
			return;
		}

		ItemStack result = recipe.assemble(new SingleRecipeInput(input));
		if (!this.hasRoomFor(result, recipe.bonusChance() > 0.0F ? 1 : 0)) {
			return;
		}

		if (level.getGameTime() % EFFECT_INTERVAL == 0) {
			this.grindingEffects(level, input);
		}

		this.progress += this.speed() / HandCrankBlockEntity.SPEED;
		if (this.progress >= recipe.time()) {
			this.progress = 0.0F;
			if (level.getRandom().nextFloat() < recipe.bonusChance()) {
				result.grow(1);
			}

			ItemStack output = this.items.get(OUTPUT);
			if (output.isEmpty()) {
				this.items.set(OUTPUT, result);
			} else {
				output.grow(result.getCount());
			}

			input.shrink(1);
		}

		this.setChanged();
	}

	private void grindingEffects(ServerLevel level, ItemStack input) {
		BlockPos pos = this.worldPosition;
		ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(input));
		level.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.3, 0.02, 0.3, 0.03);
		level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.12F, 0.6F + level.getRandom().nextFloat() * 0.1F);
	}

	private @Nullable MillingRecipe recipeFor(ServerLevel level, ItemStack stack) {
		return this.recipes.getRecipeFor(new SingleRecipeInput(stack), level).map(holder -> holder.value()).orElse(null);
	}

	private boolean hasRoomFor(ItemStack result, int extra) {
		ItemStack output = this.items.get(OUTPUT);
		return output.isEmpty()
			|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() + extra <= output.getMaxStackSize();
	}

	/** Moves as much of the held stack as fits into the millstone. Returns false when it cannot be ground at all. */
	boolean insertFromHand(Player player, ItemStack held) {
		if (!this.canPlaceItem(INPUT, held)) {
			return false;
		}

		ItemStack input = this.items.get(INPUT);
		if (input.isEmpty()) {
			this.setItem(INPUT, held.consumeAndReturn(held.getCount(), player));
		} else if (ItemStack.isSameItemSameComponents(input, held)) {
			int moved = Math.min(held.getCount(), input.getMaxStackSize() - input.getCount());
			input.grow(moved);
			held.consume(moved, player);
			this.setChanged();
		}

		return true;
	}

	void useWithEmptyHand(Player player) {
		int slot = !this.items.get(OUTPUT).isEmpty() ? OUTPUT : INPUT;
		if (slot == OUTPUT || player.isSecondaryUseActive() && !this.items.get(INPUT).isEmpty()) {
			player.getInventory().placeItemBackInInventory(this.removeItemNoUpdate(slot), Prediction.SERVER_ONLY);
			this.setChanged();
			return;
		}

		ItemStack input = this.items.get(INPUT);
		Component message;
		if (this.isOverloaded()) {
			message = Component.translatable("message.bigfatmod.overloaded");
		} else if (this.speed() == 0.0F) {
			message = Component.translatable("message.bigfatmod.needs_rotation");
		} else if (input.isEmpty()) {
			message = Component.translatable("message.bigfatmod.millstone.empty");
		} else {
			message = Component.translatable("message.bigfatmod.millstone.grinding", input.getCount(), input.getHoverName());
		}

		player.sendOverlayMessage(message);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUTPUT;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == INPUT && this.level instanceof ServerLevel serverLevel && this.recipeFor(serverLevel, stack) != null;
	}

	@Override
	public int getContainerSize() {
		return this.items.size();
	}

	@Override
	public boolean isEmpty() {
		return this.items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
		if (!removed.isEmpty()) {
			this.setChanged();
		}

		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot == INPUT && !ItemStack.isSameItemSameComponents(stack, this.items.get(INPUT))) {
			this.progress = 0.0F;
		}

		this.items.set(slot, stack);
		stack.limitSize(this.getMaxStackSize(stack));
		this.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		this.items.clear();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
		this.progress = input.getFloatOr("progress", 0.0F);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putFloat("progress", this.progress);
	}
}
