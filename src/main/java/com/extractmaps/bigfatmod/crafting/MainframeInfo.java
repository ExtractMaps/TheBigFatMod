package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a screen shows about a mainframe.
 *
 * @param goal what it makes, or nothing
 * @param secondsLeft a guess, or -1
 */
public record MainframeInfo(BlockPos pos, long memory, int processors, int use, Optional<Entry> goal, long sent, long total, int secondsLeft) {
	public static final StreamCodec<RegistryFriendlyByteBuf, MainframeInfo> STREAM_CODEC = StreamCodec.of(
		(buffer, info) -> {
			buffer.writeBlockPos(info.pos);
			buffer.writeVarLong(info.memory);
			buffer.writeVarInt(info.processors);
			buffer.writeVarInt(info.use);
			ByteBufCodecs.optional(Entry.STREAM_CODEC).encode(buffer, info.goal);
			buffer.writeVarLong(info.sent);
			buffer.writeVarLong(info.total);
			buffer.writeVarInt(info.secondsLeft);
		},
		buffer -> new MainframeInfo(
			buffer.readBlockPos(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(), ByteBufCodecs.optional(Entry.STREAM_CODEC).decode(buffer),
			buffer.readVarLong(), buffer.readVarLong(), buffer.readVarInt()
		)
	);

	public float progress() {
		return this.total == 0 ? 0.0F : (float)this.sent / this.total;
	}
}
