package com.extractmaps.bigfatmod.qol.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.mixin.AbstractFurnaceBlockEntityAccessor;
import com.extractmaps.bigfatmod.qol.mixin.BrewingStandBlockEntityAccessor;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Reads what a machine is doing. Machines of The Big Fat Mod are asked for their public methods {@code Component status()}
 * and {@code float progress()} by name, so that this mod also runs without them. Either one may be missing.
 */
public final class MachineInfo {
	/** Further than anyone can normally reach, but too close to spy on far away places. */
	private static final double MAX_DISTANCE = 16;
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
		return entity == null ? null : read(entity);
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
		} else if (BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getNamespace().equals(QualityOfLife.NAMESPACE)) {
			status = (Component)call(STATUS, entity);
			if (call(PROGRESS, entity) instanceof Float part && part >= 0) {
				progress = Math.min(part, 1);
			}
		} else {
			return null;
		}
		return new LookReply(entity.getBlockPos(), Optional.ofNullable(status), progress);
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
