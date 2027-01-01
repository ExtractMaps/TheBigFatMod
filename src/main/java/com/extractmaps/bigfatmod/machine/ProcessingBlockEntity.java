package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Works on the items in its input slots while it turns. */
public class ProcessingBlockEntity extends RotationBlockEntity implements WorldlyContainer, MenuProvider {
	private static final int EFFECT_INTERVAL = 8;
	/** Recipes can change when a data pack is loaded, so they are looked up again now and then. */
	private static final int LOOKUP_INTERVAL = 40;

	private final Machine machine;
	private final NonNullList<ItemStack> items;
	private final int[] inputSlots;
	private final int[] outputSlots;
	private final int[] allSlots;
	private @Nullable MachineRecipe recipe;
	private boolean inputChanged = true;
	/** In ticks at hand crank speed. */
	private float progress;
	private final ContainerData menuData = new ContainerData() {
		@Override
		public int get(int id) {
			return switch (id) {
				case ProcessingMenu.DATA_PROGRESS -> ProcessingBlockEntity.this.progressForMenu();
				case ProcessingMenu.DATA_SPEED -> Math.round(Math.abs(ProcessingBlockEntity.this.speed()));
				case ProcessingMenu.DATA_PROBLEM -> ProcessingBlockEntity.this.isJammed() ? ProcessingMenu.JAMMED : ProcessingBlockEntity.this.isOverloaded() ? ProcessingMenu.OVERLOADED : 0;
				default -> 0;
			};
		}

		@Override
		public void set(int id, int value) {
			// Players only look at these numbers.
		}

		@Override
		public int getCount() {
			return ProcessingMenu.DATA_COUNT;
		}
	};

	public ProcessingBlockEntity(BlockPos pos, BlockState state) {
		super(((ProcessingBlock)state.getBlock()).machine().blockEntity(), pos, state);
		this.machine = ((ProcessingBlock)state.getBlock()).machine();
		this.items = NonNullList.withSize(this.machine.inputs() + 1, ItemStack.EMPTY);
		this.inputSlots = IntStream.range(0, this.machine.inputs()).toArray();
		this.allSlots = IntStream.rangeClosed(0, this.machine.inputs()).toArray();
		this.outputSlots = new int[] {this.machine.output()};
	}

	public Machine machine() {
		return this.machine;
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side.getAxis() == Direction.Axis.Y;
	}

	@Override
	public int powerUsed() {
		return this.machine.power();
	}

	protected void serverTick(ServerLevel level) {
		if (this.inputChanged || (level.getGameTime() + this.worldPosition.asLong()) % LOOKUP_INTERVAL == 0) {
			this.findRecipe(level);
		}

		MachineRecipe current = this.recipe;
		if (this.speed() == 0.0F || current == null) {
			return;
		}

		MachineInput input = this.input();
		ItemStack result = current.assemble(input);
		if (!this.hasRoomFor(result, current.bonusChance() > 0.0F ? 1 : 0)) {
			return;
		}

		if (level.getGameTime() % EFFECT_INTERVAL == 0) {
			this.effects(level, input);
		}

		this.progress += Math.abs(this.speed()) / HandCrankBlockEntity.SPEED;
		if (this.progress >= current.time()) {
			this.progress = 0.0F;
			List<Integer> slots = current.slotsFor(input);
			if (slots == null) {
				this.inputChanged = true;
				return;
			}

			if (level.getRandom().nextFloat() < current.bonusChance()) {
				result.grow(1);
			}

			ItemStack output = this.items.get(this.machine.output());
			if (output.isEmpty()) {
				this.items.set(this.machine.output(), result);
			} else {
				output.grow(result.getCount());
			}

			for (int i = 0; i < slots.size(); i++) {
				input.getItem(slots.get(i)).shrink(current.ingredients().get(i).count());
			}

			this.inputChanged = true;
		}

		super.setChanged();
	}

	protected boolean hasWork() {
		return this.recipe != null;
	}

	private void findRecipe(ServerLevel level) {
		this.inputChanged = false;
		MachineRecipe found = this.input().isEmpty() ? null : this.machine.recipes().find(level, this.input());
		if (found != this.recipe) {
			// A reload gives the same recipe as a new object, which must not cost the player the work so far.
			if (found == null || this.recipe != null && !ItemStack.isSameItemSameComponents(found.result().create(), this.recipe.result().create())) {
				this.progress = 0.0F;
			}

			this.recipe = found;
		}
	}

	private MachineInput input() {
		return new MachineInput(this.items.subList(0, this.machine.inputs()));
	}

	private void effects(ServerLevel level, MachineInput input) {
		BlockPos pos = this.worldPosition;
		for (ItemStack stack : input.items()) {
			if (!stack.isEmpty()) {
				ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));
				level.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4 / input.size() + 1, 0.3, 0.02, 0.3, 0.03);
			}
		}

		// The press only makes a sound each time it comes down, and softly.
		if (this.machine != Machine.PRESS || level.getGameTime() % (EFFECT_INTERVAL * 5) == 0) {
			float volume = this.machine == Machine.PRESS ? 0.05F : 0.12F;
			level.playSound(null, pos, this.machine.sound(), SoundSource.BLOCKS, volume, 0.6F + level.getRandom().nextFloat() * 0.1F);
		}
	}

	private boolean hasRoomFor(ItemStack result, int extra) {
		ItemStack output = this.items.get(this.machine.output());
		return output.isEmpty()
			|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() + extra <= output.getMaxStackSize();
	}

	@Override
	public Component getDisplayName() {
		return this.getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new ProcessingMenu(this.machine, containerId, inventory, this, this.menuData);
	}

	/** How far the work is, from 0 to 1, or a negative number without work. The quality of life mod finds this by name. */
	public float progress() {
		return this.recipe == null ? -1.0F : Math.min(1.0F, this.progress / this.recipe.time());
	}

	private int progressForMenu() {
		return this.recipe == null ? 0 : (int)Math.min(ProcessingMenu.PROGRESS_STEPS, this.progress * ProcessingMenu.PROGRESS_STEPS / this.recipe.time());
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? this.outputSlots : side == Direction.UP ? this.inputSlots : this.allSlots;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == this.machine.output();
	}

	/** One kind of item never fills two input slots, so that hoppers leave room for the others. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot == this.machine.output() || this.level == null || !this.machine.recipes().uses(this.level, stack)) {
			return false;
		}

		for (int other = 0; other < this.machine.inputs(); other++) {
			if (other != slot && ItemStack.isSameItemSameComponents(this.items.get(other), stack)) {
				return false;
			}
		}

		return true;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.inputChanged = true;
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
		this.inputChanged = true;
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot != this.machine.output() && !ItemStack.isSameItemSameComponents(stack, this.items.get(slot))) {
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
