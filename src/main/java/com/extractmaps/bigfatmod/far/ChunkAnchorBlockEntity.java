package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Keeps the chunks that its network is in running while nobody is near. */
public class ChunkAnchorBlockEntity extends FarBlockEntity {
	/** The chunks around its own that it can reach, in every direction. */
	public static final int REACH = 3;
	public static final int WIDTH = REACH * 2 + 1;
	private static final int POWER_USE = 60;
	/** Renewed all the time while the anchor works. They are saved, so that the chunks are there again after a restart, and the anchor can go on. */
	private static final TicketType TICKET = Registry.register(
		BuiltInRegistries.TICKET_TYPE,
		BigFatMod.id("chunk_anchor"),
		new TicketType(200, TicketType.FLAG_PERSIST | TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE)
	);
	/** Loads a chunk fully, with everything in it running. */
	private static final int TICKET_RADIUS = 2;
	/** How many anchors of one player work at the same time. */
	public static final GameRule<Integer> LIMIT = GameRuleBuilder.forInteger(4).range(0, 1000).category(GameRuleCategory.MISC).buildAndRegister(BigFatMod.id("chunk_anchors"));
	private static final Map<UUID, Set<GlobalPos>> WORKING = new HashMap<>();
	private static final UUID NOBODY = new UUID(0, 0);

	private UUID owner = NOBODY;
	private long loaded;
	private boolean tooMany;

	public ChunkAnchorBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.ANCHOR, ModBlockEntities.CHUNK_ANCHOR, pos, state);
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WORKING.clear());
	}

	public void setOwner(Player player) {
		this.owner = player.getUUID();
		this.setChangedQuietly();
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	private void stop() {
		this.loaded = 0;
		if (this.level != null) {
			Set<GlobalPos> working = WORKING.get(this.owner);
			if (working != null) {
				working.remove(GlobalPos.of(this.level.dimension(), this.worldPosition));
			}
		}
	}

	@Override
	protected void slowTick(ServerLevel level) {
		Network network = this.network();
		if (!this.isOnline() || network == null) {
			this.stop();
			return;
		}
		Set<GlobalPos> working = WORKING.computeIfAbsent(this.owner, owner -> new HashSet<>());
		GlobalPos here = GlobalPos.of(level.dimension(), this.worldPosition);
		if (!working.contains(here) && working.size() >= level.getGameRules().get(LIMIT)) {
			this.tooMany = true;
			this.loaded = 0;
			return;
		}
		this.tooMany = false;
		working.add(here);
		ChunkPos own = ChunkPos.containing(this.worldPosition);
		long now = 0;
		for (int i = 0; i < WIDTH * WIDTH; i++) {
			ChunkPos chunk = new ChunkPos(own.x() + i % WIDTH - REACH, own.z() + i / WIDTH - REACH);
			if (network.chunks().contains(chunk.pack())) {
				now |= 1L << i;
				level.getChunkSource().addTicketWithRadius(TICKET, chunk, TICKET_RADIUS);
			}
		}
		this.loaded = now;
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		this.stop();
	}

	public boolean isLoading(ChunkPos chunk) {
		ChunkPos own = ChunkPos.containing(this.worldPosition);
		int x = chunk.x() - own.x() + REACH;
		int z = chunk.z() - own.z() + REACH;
		return x >= 0 && z >= 0 && x < WIDTH && z < WIDTH && (this.loaded >> z * WIDTH + x & 1) != 0;
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.networkState().ordinal(),
			() -> this.loaded,
			() -> this.tooMany ? 1 : 0,
			() -> this.level instanceof ServerLevel serverLevel ? serverLevel.getGameRules().get(LIMIT) : 0,
			() -> 0
		);
	}

	@Override
	public Component status() {
		return this.networkState() != NetworkState.ONLINE
			? super.status()
			: this.tooMany ? Component.translatable("gui.bigfatmod.anchor.too_many") : Component.translatable("gui.bigfatmod.anchor.chunks", Long.bitCount(this.loaded));
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.owner = input.read("owner", UUIDUtil.CODEC).orElse(NOBODY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("owner", UUIDUtil.CODEC, this.owner);
	}
}
