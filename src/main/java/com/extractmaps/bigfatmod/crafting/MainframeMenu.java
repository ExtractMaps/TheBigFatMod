package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What a mainframe is doing. */
public class MainframeMenu extends AbstractContainerMenu {
	public static final int BUTTON_USE = 0;
	public static final int BUTTON_CANCEL = 1;
	private static final int INTERVAL = 10;

	/** For this screen, and for the list of jobs in a terminal. */
	public record Jobs(int menu, List<MainframeInfo> mainframes) implements CustomPacketPayload {
		public static final Type<Jobs> TYPE = new Type<>(BigFatMod.id("jobs"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Jobs> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Jobs::menu, MainframeInfo.STREAM_CODEC.apply(ByteBufCodecs.list()), Jobs::mainframes, Jobs::new
		);

		@Override
		public Type<Jobs> type() {
			return TYPE;
		}
	}

	private final @Nullable MainframeBlockEntity mainframe;
	private @Nullable Player viewer;
	private int untilNext;
	private @Nullable MainframeInfo info;

	public MainframeMenu(int containerId) {
		this(containerId, null);
	}

	MainframeMenu(int containerId, @Nullable MainframeBlockEntity mainframe) {
		super(ModMenus.MAINFRAME, containerId);
		this.mainframe = mainframe;
	}

	public @Nullable MainframeInfo info() {
		return this.info;
	}

	public void receive(Jobs jobs) {
		this.info = jobs.mainframes.isEmpty() ? null : jobs.mainframes.getFirst();
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.mainframe != null && this.viewer instanceof ServerPlayer player && --this.untilNext < 0 && ServerPlayNetworking.canSend(player, Jobs.TYPE)) {
			this.untilNext = INTERVAL;
			ServerPlayNetworking.send(player, new Jobs(this.containerId, List.of(this.mainframe.info())));
		}
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.mainframe == null) {
			return false;
		} else if (button == BUTTON_USE) {
			this.mainframe.nextUse();
		} else {
			this.mainframe.cancel();
		}

		this.untilNext = 0;
		return true;
	}

	/** The block that was clicked can be further away than the one that runs the job. */
	@Override
	public boolean stillValid(Player player) {
		this.viewer = player;
		return this.mainframe == null || this.mainframe.isMain() && !this.mainframe.isRemoved() && player.isWithinBlockInteractionRange(this.mainframe.getBlockPos(), 16.0);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}
}
