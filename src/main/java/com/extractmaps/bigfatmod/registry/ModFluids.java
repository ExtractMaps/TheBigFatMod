package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.fluid.PipedFluid;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;

public final class ModFluids {
	private static final List<Fluid> ALL = new ArrayList<>();

	public static final Fluid STEAM = register("steam", 400, true);
	public static final Fluid MOLTEN_IRON = register("molten_iron", 1800, false);
	public static final Fluid MOLTEN_COPPER = register("molten_copper", 1350, false);
	public static final Fluid MOLTEN_GOLD = register("molten_gold", 1330, false);
	public static final Fluid MOLTEN_TIN = register("molten_tin", 500, false);
	public static final Fluid MOLTEN_BRONZE = register("molten_bronze", 1200, false);
	public static final Fluid MOLTEN_STEEL = register("molten_steel", 1800, false);

	private ModFluids() {
	}

	public static void init() {
	}

	public static List<Fluid> all() {
		return Collections.unmodifiableList(ALL);
	}

	public static boolean isMetal(Fluid fluid) {
		return fluid != STEAM && ALL.contains(fluid);
	}

	private static Fluid register(String name, int temperature, boolean gas) {
		Fluid fluid = Registry.register(BuiltInRegistries.FLUID, BigFatMod.id(name), new PipedFluid());
		ALL.add(fluid);
		FluidVariantAttributes.register(fluid, new FluidVariantAttributeHandler() {
			@Override
			public Component getName(FluidVariant variant) {
				return Component.translatable("fluid.bigfatmod." + name);
			}

			@Override
			public int getTemperature(FluidVariant variant) {
				return temperature;
			}

			@Override
			public boolean isLighterThanAir(FluidVariant variant) {
				return gas;
			}
		});
		return fluid;
	}
}
