package com.cakemod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The message the client sends to the server when you hold R or L.
 *
 * <p>Your keyboard is only known to the client, but your size is owned by the server.
 * So the client has to <i>ask</i>: "this player wants to grow". A message like that is
 * called a packet, and the data inside it is the payload.
 *
 * <p>A Java {@code record} is a tiny class that just holds values. This one holds a single
 * true/false: {@code grow} is true for "bigger" and false for "smaller".
 */
public record ResizePayload(boolean grow) implements CustomPacketPayload {
	/** The packet's unique name, "cakemod:resize", so the game can tell packets apart. */
	public static final CustomPacketPayload.Type<ResizePayload> TYPE = new CustomPacketPayload.Type<>(CakeMod.id("resize"));

	/**
	 * How to turn the payload into bytes and back. Read it as: "it is made of one boolean;
	 * get it with grow(); rebuild the payload with new ResizePayload(...)".
	 */
	public static final StreamCodec<RegistryFriendlyByteBuf, ResizePayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, ResizePayload::grow, ResizePayload::new);

	@Override
	public CustomPacketPayload.Type<ResizePayload> type() {
		return TYPE;
	}
}
