package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crafting.MainframeBlock;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.CableBlockEntity;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkBlock;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NexusCoreBlock;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Models that depend on the blocks around them: cables, racks of drives, and the core. */
public final class NetworkModels {
	private static final int PIXELS = 16;
	private static final int SHEET = 64;
	private static final int[] CORE_SIZES = {3, 5, 7};

	private NetworkModels() {
	}

	public static void register() {
		ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, context) -> {
			BlockState state = context.state();
			if (state.getBlock() instanceof CableBlock cable) {
				return new CableModel(model, cable, context, state);
			} else if (state.is(ModBlocks.DRIVE_BAY)) {
				return new DriveModel(model, context);
			} else if (state.getBlock() instanceof MainframeBlock && state.getValue(MainframeBlock.FORMED)) {
				return new MainframeModel(model, context);
			} else if (state.is(ModBlocks.NEXUS_CORE) && state.getValue(NexusCoreBlock.COMPLETE)) {
				return new CoreModel(model, context, state.getValue(NexusCoreBlock.LIT));
			}

			return model;
		}));
	}

	private static Material.Baked material(ModelModifier.AfterBakeBlock.Context context, String name) {
		return context.baker().materials().get(new Material(BigFatMod.id("block/" + name)), () -> "bigfatmod " + name);
	}

	/** What is to the left when looking at this face from outside. */
	private static Direction leftOf(Direction face) {
		return switch (face) {
			case NORTH -> Direction.EAST;
			case SOUTH, UP, DOWN -> Direction.WEST;
			case WEST -> Direction.NORTH;
			case EAST -> Direction.SOUTH;
		};
	}

	private static Direction topOf(Direction face) {
		return switch (face) {
			case UP -> Direction.NORTH;
			case DOWN -> Direction.SOUTH;
			default -> Direction.UP;
		};
	}

	/**
	 * A rectangle on a face. Everything is in pixels from the top left, as on a picture of that face.
	 *
	 * @param depth how far it is inside the block
	 * @param sheet how wide the texture is
	 */
	private static QuadEmitter rect(QuadEmitter emitter, Material.Baked material, Direction face, float left, float top, float right, float bottom, float depth, float u, float v, float sheet) {
		emitter.square(face, left / PIXELS, 1 - bottom / PIXELS, right / PIXELS, 1 - top / PIXELS, depth / PIXELS);
		float width = right - left;
		float height = bottom - top;
		emitter.uv(0, u / sheet, v / sheet).uv(1, u / sheet, (v + height) / sheet).uv(2, (u + width) / sheet, (v + height) / sheet).uv(3, (u + width) / sheet, v / sheet);
		emitter.materialBake(material, MutableQuadView.BAKE_NORMALIZED);
		emitter.color(-1, -1, -1, -1);
		// Only what lies on the outside can be hidden by the block next to it.
		emitter.cullFace(depth <= 0 ? face : null);
		return emitter;
	}

	private abstract static class Joined extends WrapperBlockStateModel {
		Joined(BlockStateModel model) {
			super(model);
		}

		/** Depends on more than the state, so it can't be shared. */
		@Override
		public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
			return null;
		}
	}

	/** One picture across every side of a finished core. */
	private static class CoreModel extends Joined {
		private final Material.Baked[] faces = new Material.Baked[CORE_SIZES.length];

		CoreModel(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context, boolean lit) {
			super(model);
			for (int i = 0; i < CORE_SIZES.length; i++) {
				this.faces[i] = material(context, "nexus_core_" + CORE_SIZES[i] + (lit ? "_on" : ""));
			}
		}

		private static int count(BlockAndTintGetter level, BlockPos pos, Direction side) {
			int count = 0;
			BlockPos.MutableBlockPos next = pos.mutable();
			while (count < CORE_SIZES[CORE_SIZES.length - 1]) {
				BlockState state = level.getBlockState(next.move(side));
				if (!state.is(ModBlocks.NEXUS_CORE) || !state.getValue(NexusCoreBlock.COMPLETE)) {
					break;
				}

				count++;
			}

			return count;
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			for (Direction face : Direction.values()) {
				if (cull.test(face)) {
					continue;
				}

				int column = count(level, pos, leftOf(face));
				int row = count(level, pos, topOf(face));
				int size = column + 1 + count(level, pos, leftOf(face).getOpposite());
				int index = (size - 3) / 2;
				if (size < 3 || index >= this.faces.length) {
					// Happens for a moment while it is being taken apart.
					this.wrapped.emitQuads(emitter, level, pos, state, random, side -> side != face);
					continue;
				}

				rect(emitter, this.faces[index], face, 0, 0, PIXELS, PIXELS, 0, column * PIXELS, row * PIXELS, size * PIXELS).emit();
			}
		}
	}

	/** A finished mainframe has one edge around all of its blocks. */
	private static class MainframeModel extends Joined {
		private final Material.Baked edge;

		MainframeModel(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context) {
			super(model);
			this.edge = material(context, "mainframe_edge");
		}

		private static boolean continues(BlockAndTintGetter level, BlockPos pos) {
			BlockState state = level.getBlockState(pos);
			return state.getBlock() instanceof MainframeBlock && state.getValue(MainframeBlock.FORMED);
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			super.emitQuads(emitter, level, pos, state, random, cull);
			float front = -0.01F;
			for (Direction face : Direction.values()) {
				if (cull.test(face)) {
					continue;
				}

				if (!continues(level, pos.relative(topOf(face)))) {
					rect(emitter, this.edge, face, 0, 0, PIXELS, 1, front, 0, 0, PIXELS).emit();
				}

				if (!continues(level, pos.relative(topOf(face).getOpposite()))) {
					rect(emitter, this.edge, face, 0, PIXELS - 1, PIXELS, PIXELS, front, 0, PIXELS - 1, PIXELS).emit();
				}

				if (!continues(level, pos.relative(leftOf(face)))) {
					rect(emitter, this.edge, face, 0, 0, 1, PIXELS, front * 2, 0, 0, PIXELS).emit();
				}

				if (!continues(level, pos.relative(leftOf(face).getOpposite()))) {
					rect(emitter, this.edge, face, PIXELS - 1, 0, PIXELS, PIXELS, front * 2, PIXELS - 1, 0, PIXELS).emit();
				}
			}
		}
	}

	/** Drives side by side share one frame, and show a light for every cell. */
	private static class DriveModel extends Joined {
		private static final int CELL_WIDTH = 6;
		private static final int CELL_HEIGHT = 2;
		private final Material.Baked frame;
		private final Material.Baked cells;

		DriveModel(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context) {
			super(model);
			this.frame = material(context, "drive_bay_frame");
			this.cells = material(context, "drive_bay_cells");
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			super.emitQuads(emitter, level, pos, state, random, cull);
			Direction face = state.getValue(NetworkBlock.FACING);
			if (cull.test(face)) {
				return;
			}

			float front = -0.01F;
			for (int edge = 0; edge < 4; edge++) {
				Direction side = edge < 2 ? topOf(face) : leftOf(face);
				boolean far = edge % 2 == 1;
				BlockState next = level.getBlockState(pos.relative(far ? side.getOpposite() : side));
				if (next.is(ModBlocks.DRIVE_BAY) && next.getValue(NetworkBlock.FACING) == face) {
					continue;
				}

				float from = far ? PIXELS - 1 : 0;
				if (edge < 2) {
					rect(emitter, this.frame, face, 0, from, PIXELS, from + 1, front, 0, from, PIXELS).emit();
				} else {
					rect(emitter, this.frame, face, from, 0, from + 1, PIXELS, front, from, 0, PIXELS).emit();
				}
			}

			if (!(level.getBlockEntityRenderData(pos) instanceof Integer lights)) {
				return;
			}

			boolean online = state.getValue(NetworkDevice.ONLINE);
			int rows = DriveBayBlockEntity.SLOTS / 2;
			for (int slot = 0; slot < DriveBayBlockEntity.SLOTS; slot++) {
				int light = DriveBayBlockEntity.light(lights, slot);
				if (light != DriveBayBlockEntity.NO_CELL) {
					int x = 2 + slot / rows * (CELL_WIDTH + 1);
					int y = 1 + slot % rows * (CELL_HEIGHT + 1);
					int v = (online ? light : 0) * CELL_HEIGHT;
					rect(emitter, this.cells, face, x, y, x + CELL_WIDTH, y + CELL_HEIGHT, front, 0, v, PIXELS).emit();
					if (online) {
						int lamp = CELL_WIDTH - 1;
						rect(emitter, this.cells, face, x + lamp, y, x + lamp + 1, y + 1, front * 2, lamp, v, PIXELS).emissive(true).emit();
					}
				}
			}
		}
	}

	/**
	 * A middle with an arm on every side that is joined. The sheet of a cable has 16 middles, one for each way its line can run, and then the arms.
	 */
	private static class CableModel extends Joined {
		private static final int PLUG_DEPTH = 3;
		private static final int LIGHTS_WIDTH = 4;
		private final CableBlock cable;
		private final int low;
		private final Material.Baked sheet;
		private final Material.Baked plug;
		private final Material.Baked lights;

		CableModel(BlockStateModel model, CableBlock cable, ModelModifier.AfterBakeBlock.Context context, BlockState state) {
			super(model);
			this.cable = cable;
			this.low = cable.kind() == CableBlock.Kind.DENSE ? 3 : 5;
			this.sheet = material(context, BuiltInRegistries.BLOCK.getKey(cable).getPath() + (state.hasProperty(CableBlock.Switch.ON) && state.getValue(CableBlock.Switch.ON) ? "_on" : ""));
			this.plug = material(context, "cable_plug");
			this.lights = material(context, "cable_lights");
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			int anchors = 0;
			if (state.getValue(CableBlock.FITTED) && level.getBlockEntityRenderData(pos) instanceof CableBlockEntity.Fitting fitting) {
				if (fitting.cover() != null) {
					Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(fitting.cover()).emitQuads(emitter, level, pos, fitting.cover(), random, cull);
					return;
				}

				anchors = fitting.anchors();
			}

			int low = this.low;
			int high = PIXELS - low;
			int width = high - low;
			int armsAt = width * 4;
			for (Direction face : Direction.values()) {
				Direction left = leftOf(face);
				Direction top = topOf(face);
				if (!joined(state, face)) {
					int ways = (joined(state, left) ? 1 : 0) | (joined(state, left.getOpposite()) ? 2 : 0) | (joined(state, top) ? 4 : 0) | (joined(state, top.getOpposite()) ? 8 : 0);
					rect(emitter, this.sheet, face, low, low, high, high, low, ways % 4 * width, ways / 4 * width, SHEET).emit();
					if (state.hasProperty(CableBlock.LOAD)) {
						int load = state.getValue(CableBlock.LOAD);
						int x = (PIXELS - LIGHTS_WIDTH) / 2;
						rect(emitter, this.lights, face, x, high - 2, x + LIGHTS_WIDTH, high - 1, low - 0.02F, 0, load, PIXELS).emissive(load > 0).emit();
					}

					if ((anchors >> face.ordinal() & 1) != 0) {
						rect(emitter, this.plug, face, low + 1, low + 1, high - 1, high - 1, low - 0.3F, low + 1, low + 1, PIXELS).emit();
					}
				} else {
					BlockState next = level.getBlockState(pos.relative(face));
					boolean plugged = !(next.getBlock() instanceof CableBlock);
					if (plugged) {
						this.emitPlug(emitter, face);
					} else if (((CableBlock)next.getBlock()).kind() != this.cable.kind()) {
						rect(emitter, this.sheet, face, low, low, high, high, 0, 0, 0, SHEET).emit();
					}
				}

				// The sides of the arms that lie in this face.
				if (joined(state, left)) {
					rect(emitter, this.sheet, face, 0, low, low, high, low, armsAt, 0, SHEET).emit();
				}

				if (joined(state, left.getOpposite())) {
					rect(emitter, this.sheet, face, high, low, PIXELS, high, low, armsAt, 0, SHEET).emit();
				}

				if (joined(state, top)) {
					rect(emitter, this.sheet, face, low, 0, high, low, low, armsAt, width, SHEET).emit();
				}

				if (joined(state, top.getOpposite())) {
					rect(emitter, this.sheet, face, low, high, high, PIXELS, low, armsAt, width, SHEET).emit();
				}
			}
		}

		private static boolean joined(BlockState state, Direction side) {
			return state.getValue(CableBlock.SIDES.get(side));
		}

		/** A plate where the cable meets a device. */
		private void emitPlug(QuadEmitter emitter, Direction side) {
			int low = this.low - 2;
			int high = PIXELS - low;
			rect(emitter, this.plug, side.getOpposite(), low, low, high, high, PIXELS - PLUG_DEPTH, low, low, PIXELS).emit();
			rect(emitter, this.plug, side, low, low, high, high, 0, low, low, PIXELS).emit();
			for (Direction face : Direction.values()) {
				if (face.getAxis() == side.getAxis()) {
					continue;
				}

				boolean across = leftOf(face).getAxis() == side.getAxis();
				boolean atStart = (across ? leftOf(face) : topOf(face)) == side;
				int from = atStart ? 0 : PIXELS - PLUG_DEPTH;
				int to = from + PLUG_DEPTH;
				if (across) {
					rect(emitter, this.plug, face, from, low, to, high, low, low, low, PIXELS).emit();
				} else {
					rect(emitter, this.plug, face, low, from, high, to, low, low, low, PIXELS).emit();
				}
			}
		}
	}
}
