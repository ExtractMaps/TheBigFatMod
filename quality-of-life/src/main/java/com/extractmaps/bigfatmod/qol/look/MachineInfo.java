package com.extractmaps.bigfatmod.qol.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.mixin.AbstractFurnaceBlockEntityAccessor;
import com.extractmaps.bigfatmod.qol.mixin.BrewingStandBlockEntityAccessor;
import com.extractmaps.bigfatmod.qol.mixin.CompoundContainerAccessor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Reads what a machine is doing. Machines of The Big Fat Mod are asked for their public methods {@code Component status()}
 * and {@code float progress()} by name, so that this mod also runs without them. Either one may be missing.
 */
public final class MachineInfo {
	/** Further than anyone can normally reach, but too close to spy on far away places. */
	private static final double MAX_DISTANCE = 16;
	/** What is in a chest can only be seen from where it can be opened. */
	private static final double REACH = 1;
	private static final int MOST_KINDS = 5;
	private static final ClassValue<Optional<Method>> STATUS = method("status", Component.class);
	private static final ClassValue<Optional<Method>> PROGRESS = method("progress", float.class);

	private MachineInfo() {
	}

	/** Null if the block has nothing to tell. */
	@Nullable
	public static LookReply read(ServerPlayer player, BlockPos pos) {
		if (player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE * MAX_DISTANCE || !player.level().isLoaded(pos)) {
			return null;
		}
		BlockEntity entity = player.level().getBlockEntity(pos);
		if (entity == null) {
			return null;
		}
		LookReply machine = read(entity);
		Container container = player.isWithinBlockInteractionRange(pos, REACH) ? container(entity) : null;
		if (container == null) {
			return machine;
		}
		if (entity instanceof BaseContainerBlockEntity lockable && !lockable.canOpen(player)) {
			return machine;
		}
		if (isUnopened(container)) {
			return new LookReply(pos, Optional.of(Component.translatable("look.bigfatmod.unopened")), -1, List.of(), 0);
		}
		return withItems(pos, machine, container);
	}

	/** Chests that stand side by side are one. */
	@Nullable
	private static Container container(BlockEntity entity) {
		BlockState state = entity.getBlockState();
		if (state.getBlock() instanceof ChestBlock chest) {
			return ChestBlock.getContainer(chest, state, entity.getLevel(), entity.getBlockPos(), true);
		}
		return entity instanceof Container container ? container : null;
	}

	/** The loot is made when the chest is opened for the first time. Counting the items would already make it. */
	private static boolean isUnopened(Container container) {
		return container instanceof RandomizableContainer random && random.getLootTable() != null
			|| container instanceof CompoundContainer && hasLoot((CompoundContainerAccessor)container);
	}

	private static boolean hasLoot(CompoundContainerAccessor both) {
		return isUnopened(both.bigfatmod$first()) || isUnopened(both.bigfatmod$second());
	}

	private static LookReply withItems(BlockPos pos, @Nullable LookReply machine, Container container) {
		List<LookReply.Content> kinds = new ArrayList<>();
		for (ItemStack stack : container) {
			if (stack.isEmpty()) {
				continue;
			}
			int same = -1;
			for (int i = 0; i < kinds.size() && same < 0; i++) {
				same = ItemStack.isSameItemSameComponents(kinds.get(i).stack(), stack) ? i : -1;
			}
			if (same < 0) {
				kinds.add(new LookReply.Content(stack.copyWithCount(1), stack.getCount()));
			} else {
				kinds.set(same, new LookReply.Content(kinds.get(same).stack(), kinds.get(same).count() + stack.getCount()));
			}
		}
		Optional<Component> status = machine == null ? Optional.empty() : machine.status();
		if (kinds.isEmpty() && machine == null) {
			status = Optional.of(Component.translatable("look.bigfatmod.empty"));
		}
		int shown = Math.min(kinds.size(), MOST_KINDS);
		return new LookReply(pos, status, machine == null ? -1 : machine.progress(), List.copyOf(kinds.subList(0, shown)), kinds.size() - shown);
	}

	@Nullable
	public static LookReply read(BlockEntity entity) {
		Component status = null;
		float progress = -1;
		if (entity instanceof AbstractFurnaceBlockEntity) {
			var data = ((AbstractFurnaceBlockEntityAccessor)entity).bigfatmod$data();
			progress = part(data.get(2), data.get(3));
		} else if (entity instanceof BrewingStandBlockEntity) {
			// This one counts down.
			var data = ((BrewingStandBlockEntityAccessor)entity).bigfatmod$data();
			progress = data.get(0) > 0 ? part(data.get(2) - data.get(0), data.get(2)) : -1;
		} else if (entity instanceof BeehiveBlockEntity hive) {
			status = Component.translatable("look.bigfatmod.bees", hive.getOccupantCount());
		} else if (entity instanceof ComparatorBlockEntity comparator) {
			status = Component.translatable("look.bigfatmod.signal", comparator.getOutputSignal());
		} else if (BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getNamespace().equals(QualityOfLife.NAMESPACE)) {
			status = (Component)call(STATUS, entity);
			if (call(PROGRESS, entity) instanceof Float part && part >= 0) {
				progress = Math.min(part, 1);
			}
		} else {
			return null;
		}
		return new LookReply(entity.getBlockPos(), Optional.ofNullable(status), progress, List.of(), 0);
	}

	private static float part(int done, int total) {
		return done > 0 && total > 0 ? Math.min((float)done / total, 1) : -1;
	}

	@Nullable
	private static Object call(ClassValue<Optional<Method>> methods, BlockEntity entity) {
		Method method = methods.get(entity.getClass()).orElse(null);
		try {
			return method == null ? null : method.invoke(entity);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not read " + entity, e);
		}
	}

	private static ClassValue<Optional<Method>> method(String name, Class<?> result) {
		return new ClassValue<>() {
			@Override
			protected Optional<Method> computeValue(Class<?> type) {
				try {
					Method method = type.getMethod(name);
					method.setAccessible(true);
					return method.getReturnType() == result ? Optional.of(method) : Optional.empty();
				} catch (NoSuchMethodException e) {
					return Optional.empty();
				}
			}
		};
	}
}
