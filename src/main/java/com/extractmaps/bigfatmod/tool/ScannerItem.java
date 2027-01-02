package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkManager;
import com.extractmaps.bigfatmod.network.NetworkMenu;
import com.extractmaps.bigfatmod.progression.Steps;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Opens the list of a network from any of its parts, and shows the devices that don't work through walls. */
public class ScannerItem extends Item implements BlockTool {
	private static final int MOST = 64;

	/** The devices that don't work. */
	public record Broken(List<BlockPos> places) implements CustomPacketPayload {
		public static final Type<Broken> TYPE = new Type<>(BigFatMod.id("broken_devices"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Broken> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), Broken::places, Broken::new
		);

		@Override
		public Type<Broken> type() {
			return TYPE;
		}
	}

	public ScannerItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		return Network.isPartOfAny(level, hit.getBlockPos());
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		ServerLevel level = player.level();
		Network network = NetworkManager.of(level).at(hit.getBlockPos());
		if (network == null) {
			return;
		}
		List<BlockPos> broken = broken(network);
		if (!broken.isEmpty() && ServerPlayNetworking.canSend(player, Broken.TYPE)) {
			ServerPlayNetworking.send(player, new Broken(broken));
		}
		player.openMenu(NetworkMenu.scan(level, hit.getBlockPos().immutable(), stack.getHoverName()));
		Steps.finish(player, "network/scanner");
	}

	public static List<BlockPos> broken(Network network) {
		return network.devices().stream().filter(device -> !device.isOnline()).map(NetworkDevice::getBlockPos).limit(MOST).toList();
	}
}
