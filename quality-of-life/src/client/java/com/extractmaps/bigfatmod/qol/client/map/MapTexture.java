package com.extractmaps.bigfatmod.qol.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.TextureSetup;

/** A square picture on the graphics card, of which single chunks can be replaced. It repeats at its sides. */
final class MapTexture implements AutoCloseable {
	static final int CHUNK = 16;
	/** Can be written to by the processor, and read by the shaders. */
	private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;
	private final GpuTexture texture;
	private final GpuTextureView view;
	private final GpuSampler sampler;

	MapTexture(String name, int size) {
		GpuDevice device = RenderSystem.getDevice();
		this.texture = device.createTexture(() -> name, USAGE, GpuFormat.RGBA8_UNORM, size, size, 1, 1);
		this.view = device.createTextureView(this.texture);
		this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
	}

	GpuTextureView view() {
		return this.view;
	}

	GpuSampler sampler() {
		return this.sampler;
	}

	TextureSetup setup() {
		return TextureSetup.singleTexture(this.view, this.sampler);
	}

	void write(NativeImage image, int x, int y) {
		image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.texture, 0, 0, x, y);
	}

	@Override
	public void close() {
		this.view.close();
		this.texture.close();
	}
}
