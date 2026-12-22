package dev.coreclient.emote;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Network messages for emotes. The client sends "core:emote" when you start (id) or stop (-1)
 * an emote; a server running the Core relay sends "core:emote_play" to nearby players.
 * On servers without the relay these are never sent, so nothing breaks.
 */
public final class EmotePayloads {
	private EmotePayloads() {}

	public record Send(int emote) implements CustomPayload {
		public static final CustomPayload.Id<Send> ID = new CustomPayload.Id<>(Identifier.of("core", "emote"));
		public static final PacketCodec<RegistryByteBuf, Send> CODEC =
				PacketCodec.tuple(PacketCodecs.VAR_INT, Send::emote, Send::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record Play(int entityId, int emote) implements CustomPayload {
		public static final CustomPayload.Id<Play> ID = new CustomPayload.Id<>(Identifier.of("core", "emote_play"));
		public static final PacketCodec<RegistryByteBuf, Play> CODEC =
				PacketCodec.tuple(PacketCodecs.VAR_INT, Play::entityId, PacketCodecs.VAR_INT, Play::emote, Play::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
