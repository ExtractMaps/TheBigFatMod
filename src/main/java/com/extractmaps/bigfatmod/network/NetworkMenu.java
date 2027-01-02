package com.extractmaps.bigfatmod.network;

import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModMenus;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** What is going on in a network. */
public class NetworkMenu extends AbstractContainerMenu {
	private static final int INTERVAL = 10;

	/** All devices of one sort. */
	public record Row(Block block, int count, int broken) {
		static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
			ByteBufCodecs.registry(Registries.BLOCK), Row::block, ByteBufCodecs.VAR_INT, Row::count, ByteBufCodecs.VAR_INT, Row::broken, Row::new
		);
	}

	public record Numbers(int state, long power, long capacity, long in, int use, int channels, int coreBlocks) {
		static final StreamCodec<RegistryFriendlyByteBuf, Numbers> CODEC = StreamCodec.of(
			(buffer, n) -> {
				buffer.writeVarInt(n.state);
				buffer.writeVarLong(n.power);
				buffer.writeVarLong(n.capacity);
				buffer.writeVarLong(n.in);
				buffer.writeVarInt(n.use);
				buffer.writeVarInt(n.channels);
				buffer.writeVarInt(n.coreBlocks);
			},
			buffer -> new Numbers(
				buffer.readVarInt(), buffer.readVarLong(), buffer.readVarLong(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()
			)
		);
	}

	public record Report(int menu, Numbers numbers, List<Row> rows) implements CustomPacketPayload {
		public static final Type<Report> TYPE = new Type<>(BigFatMod.id("network_report"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Report::menu, Numbers.CODEC, Report::numbers, Row.CODEC.apply(ByteBufCodecs.list()), Report::rows, Report::new
		);

		@Override
		public Type<Report> type() {
			return TYPE;
		}
	}

	private final @Nullable Level level;
	private final BlockPos pos;
	private @Nullable Player viewer;
	private int untilNext;
	/** On the player's side: the last one that came. */
	private @Nullable Report report;

	public NetworkMenu(int containerId) {
		this(containerId, null, BlockPos.ZERO);
	}

	NetworkMenu(int containerId, @Nullable Level level, BlockPos pos) {
		super(ModMenus.NETWORK, containerId);
		this.level = level;
		this.pos = pos;
	}

	static MenuProvider provider(Level level, BlockPos pos) {
		return new SimpleMenuProvider((id, inventory, player) -> new NetworkMenu(id, level, pos), level.getBlockState(pos).getBlock().getName());
	}

	/** For looking at a network from any of its parts. */
	public static MenuProvider scan(Level level, BlockPos pos, Component title) {
		return new SimpleMenuProvider((id, inventory, player) -> new NetworkMenu(id, level, pos), title);
	}

	public @Nullable Report report() {
		return this.report;
	}

	public void receive(Report report) {
		this.report = report;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.level instanceof ServerLevel serverLevel && this.viewer instanceof ServerPlayer player && --this.untilNext < 0) {
			this.untilNext = INTERVAL;
			Network network = NetworkManager.of(serverLevel).at(this.pos);
			if (network != null && ServerPlayNetworking.canSend(player, Report.TYPE)) {
				ServerPlayNetworking.send(player, makeReport(this.containerId, network));
			}
		}
	}

	private static Report makeReport(int menu, Network network) {
		Map<Block, int[]> counts = new LinkedHashMap<>();
		for (NetworkDevice device : network.devices()) {
			int[] count = counts.computeIfAbsent(device.getBlockState().getBlock(), block -> new int[2]);
			count[0]++;
			count[1] += device.isOnline() ? 0 : 1;
		}

		List<Row> rows = new ArrayList<>();
		counts.forEach((block, count) -> rows.add(new Row(block, count[0], count[1])));
		return new Report(
			menu,
			new Numbers(
				network.state().ordinal(), network.storedPower(), network.powerCapacity(), network.powerIn(), network.powerUse(), network.channelsUsed(), network.coreBlocks()
			),
			rows
		);
	}

	@Override
	public boolean stillValid(Player player) {
		this.viewer = player;
		return this.level == null
			|| Network.isPartOfAny(this.level, this.pos) && player.isWithinBlockInteractionRange(this.pos, 4.0);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}
}
