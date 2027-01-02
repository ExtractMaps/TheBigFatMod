package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.card.Configurable;
import com.extractmaps.bigfatmod.card.SettingsCardItem;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.terminal.WirelessTerminalItem;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A full block that is a device of a network. Its front faces the player. */
public class NetworkBlock extends BaseEntityBlock implements NetworkPart {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	private final BiFunction<BlockPos, BlockState, NetworkDevice> entity;

	public NetworkBlock(BiFunction<BlockPos, BlockState, NetworkDevice> entity, BlockBehaviour.Properties properties) {
		super(properties);
		this.entity = entity;
		this.registerDefaultState(this.stateDefinition.any().setValue(this.facing(), Direction.NORTH).setValue(NetworkDevice.ONLINE, false));
	}

	protected EnumProperty<Direction> facing() {
		return FACING;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(this.facing(), NetworkDevice.ONLINE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public boolean joinsNetwork(BlockState state, Direction side) {
		return true;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		NetworkPart.placed(state, level, pos, oldState);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		NetworkManager.of(level).changed(pos);
	}

	@Override
	protected InteractionResult useItemOn(
		ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult
	) {
		if (stack.getItem() instanceof SettingsCardItem && level.getBlockEntity(pos) instanceof Configurable device) {
			if (!level.isClientSide()) {
				SettingsCardItem.use(stack, level.getBlockEntity(pos), player);
			}

			return InteractionResult.SUCCESS;
		} else if (stack.getItem() instanceof WirelessTerminalItem && level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon) {
			if (!level.isClientSide()) {
				beacon.link(stack, player);
			}

			return InteractionResult.SUCCESS;
		}

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!(level.getBlockEntity(pos) instanceof MenuProvider provider)) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			player.openMenu(provider);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return this.entity.apply(pos, state);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(this.facing(), rotation.rotate(state.getValue(this.facing())));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(this.facing())));
	}
}
