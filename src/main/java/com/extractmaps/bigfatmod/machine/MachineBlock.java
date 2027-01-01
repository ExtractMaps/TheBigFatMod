package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.settings.TechnologySettings;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A machine or generator with a front, which moves while it works. */
public class MachineBlock extends DeviceBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Whether it is working. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final float SOUND_CHANCE = 0.12F;

	public MachineBlock(Device device, BiFunction<BlockPos, BlockState, DeviceBlockEntity> entity, BlockBehaviour.Properties properties) {
		super(device, entity, properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The game calls this on the player's side only. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}

		float volume = TechnologySettings.machineVolume();
		if (volume > 0.0F && random.nextFloat() < SOUND_CHANCE) {
			float pitch = (this.device() == Device.STEAM_TURBINE ? 1.5F : 0.7F) + random.nextFloat() * 0.15F;
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.sound(), SoundSource.BLOCKS, volume * this.loudness(), pitch, false);
		}

		if (random.nextFloat() < TechnologySettings.effectChance()) {
			Direction facing = state.getValue(FACING);
			double aside = random.nextDouble() * 0.5 - 0.25;
			double x = pos.getX() + 0.5 + facing.getStepX() * 0.52 + facing.getStepZ() * aside;
			double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.52 + facing.getStepX() * aside;
			level.addParticle(this.particle(), x, pos.getY() + 0.3 + random.nextDouble() * 0.3, z, 0.0, 0.0, 0.0);
		}
	}

	private SoundEvent sound() {
		return switch (this.device()) {
			case CRUSHER -> SoundEvents.GRINDSTONE_USE;
			case PLATE_PRESS -> SoundEvents.PISTON_EXTEND;
			case STEAM_TURBINE -> SoundEvents.BEACON_AMBIENT;
			case CHARGER -> SoundEvents.AMETHYST_BLOCK_RESONATE;
			case ETCHER -> SoundEvents.UI_STONECUTTER_TAKE_RESULT;
			case MATTER_COMPACTOR -> SoundEvents.PISTON_CONTRACT;
			case RESONANCE_GENERATOR, GROWTH_ACCELERATOR -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case LASER_DRILL -> SoundEvents.BEACON_AMBIENT;
			default -> SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
		};
	}

	private float loudness() {
		return switch (this.device()) {
			case CRUSHER -> 0.15F;
			case PLATE_PRESS, MATTER_COMPACTOR -> 0.2F;
			case STEAM_TURBINE -> 0.4F;
			default -> 0.8F;
		};
	}

	private ParticleOptions particle() {
		return switch (this.device()) {
			case CRUSHER -> ParticleTypes.WHITE_ASH;
			case PLATE_PRESS -> ParticleTypes.CRIT;
			case STEAM_TURBINE -> ParticleTypes.CLOUD;
			case CHARGER, ETCHER, LASER_DRILL -> ParticleTypes.ELECTRIC_SPARK;
			case RESONANCE_GENERATOR -> ParticleTypes.PORTAL;
			case GROWTH_ACCELERATOR -> ParticleTypes.HAPPY_VILLAGER;
			case MATTER_COMPACTOR -> ParticleTypes.PORTAL;
			default -> ParticleTypes.SMOKE;
		};
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
