package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Mines a square area below it, layer by layer. It takes only ores, and puts plain rock in their place, or it takes everything. */
public class LaserDrillBlockEntity extends DeviceBlockEntity {
	/** How wide the area can be. */
	public static final List<Integer> SIZES = List.of(9, 17, 33);
	private static final int CHECKS_A_TICK = 64;
	/** With 100 NV a tick, that is 5 blocks a second. */
	private static final int TICKS_A_BLOCK = 4;

	private int size;
	private boolean everything;
	/** Counts the blocks of the area, from the corner of the top layer on. */
	private int next;
	private int worked;
	private boolean done;
	/** What did not fit into the slots yet. */
	private final List<ItemStack> waiting = new ArrayList<>();

	public LaserDrillBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	private int width() {
		return SIZES.get(this.size);
	}

	private int layer() {
		return this.worldPosition.getY() - 1 - this.next / (this.width() * this.width());
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		if (!this.store()) {
			return DeviceStatus.OUTPUT_FULL;
		} else if (this.done) {
			return DeviceStatus.DONE;
		} else if (this.power < this.device.rate()) {
			return DeviceStatus.NO_POWER;
		}

		this.power -= this.device.rate();
		this.worked = Math.min(TICKS_A_BLOCK, this.worked + 1);
		this.setChangedQuietly();
		int width = this.width();
		for (int i = 0; i < CHECKS_A_TICK; i++) {
			if (this.layer() < level.getMinY()) {
				this.done = true;
				break;
			}

			int cell = this.next % (width * width);
			BlockPos target = new BlockPos(this.worldPosition.getX() - width / 2 + cell % width, this.layer(), this.worldPosition.getZ() - width / 2 + cell / width);
			if (level.isLoaded(target) && this.wants(level, target)) {
				if (this.worked < TICKS_A_BLOCK) {
					break;
				}

				this.worked = 0;
				this.mine(level, target);
				this.next++;
				break;
			}

			this.next++;
		}

		return DeviceStatus.WORKING;
	}

	private boolean wants(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}

		return this.everything || state.is(ConventionalBlockTags.ORES);
	}

	private void mine(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		this.waiting.addAll(Block.getDrops(state, level, pos, null, null, new ItemStack(Items.NETHERITE_PICKAXE)));
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
		level.setBlockAndUpdate(pos, this.everything ? Blocks.AIR.defaultBlockState() : rock(state));
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
		this.store();
	}

	/** Fills the hole, so that nobody falls into it. */
	private static BlockState rock(BlockState ore) {
		return (ore.is(ConventionalBlockTags.ORES_IN_GROUND_DEEPSLATE) ? Blocks.DEEPSLATE : ore.is(ConventionalBlockTags.ORES_IN_GROUND_NETHERRACK) ? Blocks.NETHERRACK : Blocks.STONE)
			.defaultBlockState();
	}

	/** Returns whether everything has found a slot. */
	private boolean store() {
		if (this.waiting.isEmpty()) {
			return true;
		}

		for (ItemStack stack : this.waiting) {
			for (ItemStack held : this.items) {
				if (ItemStack.isSameItemSameComponents(held, stack)) {
					int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
					held.grow(moved);
					stack.shrink(moved);
				}
			}

			for (int slot = 0; slot < this.items.size() && !stack.isEmpty(); slot++) {
				if (this.items.get(slot).isEmpty()) {
					this.items.set(slot, stack.split(stack.getMaxStackSize()));
				}
			}
		}

		this.waiting.removeIf(ItemStack::isEmpty);
		this.setChanged();
		return this.waiting.isEmpty();
	}

	@Override
	boolean pressButton(int button) {
		if (button == DeviceMenu.BUTTON_CHOICE) {
			this.size = (this.size + 1) % SIZES.size();
		} else if (button == DeviceMenu.BUTTON_WHAT) {
			this.everything = !this.everything;
		} else {
			return super.pressButton(button);
		}

		// A new area starts from the top again.
		this.next = 0;
		this.done = false;
		this.setChanged();
		return true;
	}

	/** How much of this layer is done. */
	@Override
	protected float laneProgress(int lane) {
		int area = this.width() * this.width();
		return lane > 0 ? 0.0F : this.done ? 1.0F : (float)(this.next % area) / area;
	}

	/** How far down it is. */
	@Override
	public float progress() {
		if (this.done || this.level == null) {
			return -1.0F;
		}

		int top = this.worldPosition.getY();
		return Math.clamp((float)(top - 1 - this.layer()) / Math.max(1, top - this.level.getMinY()), 0.0F, 1.0F);
	}

	@Override
	protected long value(Value value) {
		return switch (value) {
			case IN -> this.deviceStatus() == DeviceStatus.WORKING ? this.device.rate() : 0;
			case CHOICE -> this.size;
			case FLUID -> this.everything ? 1 : 0;
			// Heights can be negative, and the screen turns this back into an int.
			case AMOUNT -> this.layer();
			default -> super.value(value);
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.size = Math.clamp(input.getIntOr("size", 0), 0, SIZES.size() - 1);
		this.everything = input.getBooleanOr("everything", false);
		this.next = Math.max(0, input.getIntOr("next", 0));
		this.done = input.getBooleanOr("done", false);
		this.waiting.clear();
		input.listOrEmpty("waiting", ItemStack.CODEC).forEach(this.waiting::add);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("size", this.size);
		output.putBoolean("everything", this.everything);
		output.putInt("next", this.next);
		output.putBoolean("done", this.done);
		var list = output.list("waiting", ItemStack.CODEC);
		this.waiting.stream().filter(stack -> !stack.isEmpty()).forEach(list::add);
	}
}
