package com.extractmaps.bigfatmod.crystal;

import com.extractmaps.bigfatmod.machine.MachineInput;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Items that react with each other in water. Every such recipe needs a charged crystal, so only those are watched. */
public final class WaterMixing {
	private static final int CHECK_INTERVAL = 5;
	/** Gives the items time to fall in, and the player time to see it. */
	private static final int SOAK_TICKS = 30;
	private static final Set<ItemEntity> CRYSTALS = Collections.newSetFromMap(new WeakHashMap<>());

	private WaterMixing() {
	}

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && item.getItem().is(ModItems.CHARGED_CRYSTAL)) {
				CRYSTALS.add(item);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK_INTERVAL == 0 && !CRYSTALS.isEmpty()) {
				CRYSTALS.removeIf(ItemEntity::isRemoved);
				// Results are new entities, so go through a copy.
				List.copyOf(CRYSTALS).forEach(WaterMixing::react);
			}
		});
	}

	/** Items bob up and down, so one just above the water counts too. */
	private static boolean floats(ItemEntity item) {
		return item.isInWater() || item.level().getFluidState(item.blockPosition().below()).is(FluidTags.WATER);
	}

	private static void react(ItemEntity crystal) {
		if (crystal.isRemoved() || crystal.getAge() < SOAK_TICKS || !floats(crystal) || !(crystal.level() instanceof ServerLevel level)) {
			return;
		}

		List<ItemEntity> near = level.getEntitiesOfClass(ItemEntity.class, crystal.getBoundingBox().inflate(0.75), item -> !item.isRemoved() && floats(item));
		MachineInput input = new MachineInput(near.stream().map(ItemEntity::getItem).toList());
		List<MachineRecipe> recipes = ModRecipes.WATER_MIXING.findAll(level, input);
		if (recipes.isEmpty()) {
			return;
		}

		MachineRecipe recipe = recipes.getFirst();
		List<Integer> slots = recipe.slotsFor(input);
		for (int i = 0; i < slots.size(); i++) {
			ItemEntity used = near.get(slots.get(i));
			ItemStack left = used.getItem().copy();
			left.shrink(recipe.ingredients().get(i).count());
			if (left.isEmpty()) {
				used.discard();
			} else {
				used.setItem(left);
			}
		}

		// Without a push, or it would hop out of a small pool.
		ItemEntity result = new ItemEntity(level, crystal.getX(), crystal.getY(), crystal.getZ(), recipe.assemble(input), 0.0, 0.0, 0.0);
		result.setDefaultPickUpDelay();
		level.addFreshEntity(result);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, crystal.getX(), crystal.getY() + 0.3, crystal.getZ(), 12, 0.25, 0.2, 0.25, 0.1);
		level.playSound(null, crystal.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
	}
}
