package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crafting.MainframeBlock;
import com.extractmaps.bigfatmod.fluid.PipeBlock;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.CableBlockEntity;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkBlock;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NexusCoreBlock;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Models that depend on the blocks around them: cables, pipes, racks of drives, and the core. */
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
			} else if (state.getBlock() instanceof PipeBlock) {
				return new PipeModel(model, context);
			} else if (state.is(ModBlocks.DRIVE_BAY)) {
				return new DriveModel(model, context);
			} else if (state.getBlock() instanceof MainframeBlock && state.getValue(MainframeBlock.FORMED)) {
				return new MainframeModel(model, context);
			} else if (state.is(ModBlocks.NEXUS_CORE) && state.getValue(NexusCoreBlock.COMPLETE)) {
				return new CoreModel(model, context, state.getValue(NexusCoreBlock.LIT));
			}

			if (state.is(ModBlocks.CLEAR_GLASS) || state.is(ModBlocks.GLOWING_GLASS)) {
				return new GlassModel(model, context, state.is(ModBlocks.GLOWING_GLASS) ? "glowing_glass_edge" : "clear_glass_edge");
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

	/** Only has an edge where the glass ends. */
	private static class GlassModel extends Joined {
		private final Material.Baked edge;

		GlassModel(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context, String edge) {
			super(model);
			this.edge = material(context, edge);
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			super.emitQuads(emitter, level, pos, state, random, cull);
			for (Direction face : Direction.values()) {
				if (cull.test(face)) {
					continue;
				}

				Direction left = leftOf(face);
				Direction top = topOf(face);
				boolean[] open = new boolean[9];
				for (int i = 0; i < 9; i++) {
					BlockPos next = pos.relative(left, 1 - i % 3).relative(top, 1 - i / 3);
					open[i] = !level.getBlockState(next).is(state.getBlock());
				}

				for (int i = 0; i < 9; i++) {
					int column = i % 3;
					int row = i / 3;
					boolean corner = column != 1 && row != 1;
					// Inner corners are only needed where both sides go on.
					if (i == 4 || !(corner ? open[i] || open[row * 3 + 1] || open[3 + column] : open[i])) {
						continue;
					}

					float x = column == 0 ? 0 : column == 1 ? 1 : PIXELS - 1;
					float y = row == 0 ? 0 : row == 1 ? 1 : PIXELS - 1;
					rect(emitter, this.edge, face, x, y, x + (column == 1 ? PIXELS - 2 : 1), y + (row == 1 ? PIXELS - 2 : 1), 0, x, y, PIXELS).emit();
				}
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
	 * A cable or pipe: a middle with an arm on every side that is joined. Its sheet has 16 middles, one for each way its line can run, and then the arms.
	 */
	private abstract static class TubeModel extends Joined {
		private final int low;
		private final int plugDepth;
		private final Material.Baked sheet;
		private final Material.Baked plug;

		/** @param low how many pixels thinner than a block it is on every side */
		TubeModel(BlockStateModel model, int low, int plugDepth, Material.Baked sheet, Material.Baked plug) {
			super(model);
			this.low = low;
			this.plugDepth = plugDepth;
			this.sheet = sheet;
			this.plug = plug;
		}

		/** Whether the two run on into each other, without a plate between them. */
		abstract boolean continues(BlockState next);

		/** What a side with a thinner neighbor looks like, or null if the neighbor is as thick as this. */
		Material.@Nullable Baked thinSheet(BlockState next) {
			return null;
		}

		/** Extra things on a side without an arm. */
		void emitOnEnd(QuadEmitter emitter, Direction face, BlockState state) {
		}

		void emitTube(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state) {
			Material.Baked[] thin = new Material.Baked[Direction.values().length];
			for (Direction side : Direction.values()) {
				if (joined(state, side)) {
					BlockState next = level.getBlockState(pos.relative(side));
					thin[side.ordinal()] = this.thinSheet(next);
					if (!this.continues(next)) {
						this.emitPlug(emitter, side);
					}
				}
			}

			int low = this.low;
			int high = PIXELS - low;
			int width = high - low;
			for (Direction face : Direction.values()) {
				Direction left = leftOf(face);
				Direction top = topOf(face);
				if (!joined(state, face) || thin[face.ordinal()] != null) {
					int ways = (joined(state, left) ? 1 : 0) | (joined(state, left.getOpposite()) ? 2 : 0) | (joined(state, top) ? 4 : 0) | (joined(state, top.getOpposite()) ? 8 : 0);
					rect(emitter, this.sheet, face, low, low, high, high, low, ways % 4 * width, ways / 4 * width, SHEET).emit();
					if (!joined(state, face)) {
						this.emitOnEnd(emitter, face, state);
					}
				}

				for (Direction side : new Direction[] {left, left.getOpposite(), top, top.getOpposite()}) {
					if (joined(state, side)) {
						this.emitArm(emitter, face, side, side == left || side == top, side.getAxis() == left.getAxis(), thin[side.ordinal()]);
					}
				}
			}
		}

		/** The side of an arm that lies in this face. It always reaches the middle of this block, however thin it is. */
		private void emitArm(QuadEmitter emitter, Direction face, Direction side, boolean atStart, boolean across, Material.@Nullable Baked thin) {
			int from = atStart ? 0 : PIXELS - this.low;
			int to = from + this.low;
			int low = thin == null ? this.low : CableBlock.Kind.NETWORK.inset();
			int high = PIXELS - low;
			int width = high - low;
			Material.Baked sheet = thin == null ? this.sheet : thin;
			if (across) {
				rect(emitter, sheet, face, from, low, to, high, low, width * 4, 0, SHEET).emit();
			} else {
				rect(emitter, sheet, face, low, from, high, to, low, width * 4, width, SHEET).emit();
			}
		}

		static boolean joined(BlockState state, Direction side) {
			return state.getValue(PipeBlock.SIDES.get(side));
		}

		/** A plate where it meets another block. */
		private void emitPlug(QuadEmitter emitter, Direction side) {
			int low = this.low - 2;
			int high = PIXELS - low;
			rect(emitter, this.plug, side.getOpposite(), low, low, high, high, PIXELS - this.plugDepth, low, low, PIXELS).emit();
			rect(emitter, this.plug, side, low, low, high, high, 0, low, low, PIXELS).emit();
			for (Direction face : Direction.values()) {
				if (face.getAxis() == side.getAxis()) {
					continue;
				}

				boolean across = leftOf(face).getAxis() == side.getAxis();
				boolean atStart = (across ? leftOf(face) : topOf(face)) == side;
				int from = atStart ? 0 : PIXELS - this.plugDepth;
				int to = from + this.plugDepth;
				if (across) {
					rect(emitter, this.plug, face, from, low, to, high, low, low, low, PIXELS).emit();
				} else {
					rect(emitter, this.plug, face, low, from, high, to, low, low, low, PIXELS).emit();
				}
			}
		}
	}

	private static class PipeModel extends TubeModel {
		PipeModel(BlockStateModel model, ModelModifier.AfterBakeBlock.Context context) {
			super(model, PipeBlock.INSET, 2, material(context, "fluid_pipe"), material(context, "pipe_flange"));
		}

		@Override
		boolean continues(BlockState next) {
			return next.getBlock() instanceof PipeBlock;
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			this.emitTube(emitter, level, pos, state);
		}
	}

	private static class CableModel extends TubeModel {
		private static final int LIGHTS_WIDTH = 4;
		private final CableBlock cable;
		private final Material.Baked plate;
		private final Material.Baked lights;
		/** The sheets of all thinner cables. */
		private final Map<String, Material.Baked> thinner = new HashMap<>();

		CableModel(BlockStateModel model, CableBlock cable, ModelModifier.AfterBakeBlock.Context context, BlockState state) {
			super(model, cable.kind().inset(), 3, material(context, sheetName(state)), material(context, "cable_plug"));
			this.cable = cable;
			this.plate = material(context, "cable_plug");
			this.lights = material(context, "cable_lights");
			if (cable.kind() == CableBlock.Kind.DENSE) {
				for (Block block : BuiltInRegistries.BLOCK) {
					if (block instanceof CableBlock other && other.kind() != CableBlock.Kind.DENSE) {
						for (BlockState each : other.getStateDefinition().getPossibleStates()) {
							this.thinner.computeIfAbsent(sheetName(each), name -> material(context, name));
						}
					}
				}
			}
		}

		private static String sheetName(BlockState state) {
			String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
			return state.hasProperty(CableBlock.Switch.ON) && state.getValue(CableBlock.Switch.ON) ? name + "_on" : name;
		}

		@Override
		boolean continues(BlockState next) {
			return next.getBlock() instanceof CableBlock;
		}

		@Override
		Material.@Nullable Baked thinSheet(BlockState next) {
			return this.cable.isThickerThan(next) ? this.thinner.get(sheetName(next)) : null;
		}

		@Override
		void emitOnEnd(QuadEmitter emitter, Direction face, BlockState state) {
			int load = state.hasProperty(CableBlock.LOAD) ? state.getValue(CableBlock.LOAD) : 0;
			if (load > 0) {
				int low = this.cable.kind().inset();
				int x = (PIXELS - LIGHTS_WIDTH) / 2;
				rect(emitter, this.lights, face, x, PIXELS - low - 2, x + LIGHTS_WIDTH, PIXELS - low - 1, low - 0.02F, 0, load, PIXELS).emissive(true).emit();
			}
		}

		@Override
		public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cull) {
			if (state.getValue(CableBlock.FITTED) && level.getBlockEntityRenderData(pos) instanceof CableBlockEntity.Fitting fitting) {
				if (fitting.cover() != null) {
					Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(fitting.cover()).emitQuads(emitter, level, pos, fitting.cover(), random, cull);
					return;
				}

				int low = this.cable.kind().inset();
				for (Direction face : Direction.values()) {
					if ((fitting.anchors() >> face.ordinal() & 1) != 0) {
						rect(emitter, this.plate, face, low + 1, low + 1, PIXELS - low - 1, PIXELS - low - 1, low - 0.3F, low + 1, low + 1, PIXELS).emit();
					}
				}
			}

			this.emitTube(emitter, level, pos, state);
		}
	}
}
