package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModFluids;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;

/** How fluids look, in screens and inside blocks. */
public final class FluidSprites {
	private static final int SIZE = 16;

	private FluidSprites() {
	}

	static void register() {
		for (Fluid fluid : ModFluids.all()) {
			Material material = new Material(BigFatMod.id("block/" + BuiltInRegistries.FLUID.getKey(fluid).getPath()));
			FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(material, material, null, null));
		}
	}

	public static TextureAtlasSprite sprite(Fluid fluid) {
		return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState()).stillMaterial().sprite();
	}

	public static int color(Fluid fluid) {
		return FluidVariantRendering.getColor(FluidVariant.of(fluid)) | 0xFF000000;
	}

	/** Fills the lower part of a rectangle. */
	static void drawGauge(GuiGraphicsExtractor graphics, Fluid fluid, int x, int y, int width, int height, int filled) {
		if (filled <= 0) {
			return;
		}

		TextureAtlasSprite sprite = sprite(fluid);
		int color = color(fluid);
		graphics.enableScissor(x, y + height - filled, x + width, y + height);
		for (int up = SIZE; up < filled + SIZE; up += SIZE) {
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y + height - up, SIZE, SIZE, color);
		}

		graphics.disableScissor();
	}
}
