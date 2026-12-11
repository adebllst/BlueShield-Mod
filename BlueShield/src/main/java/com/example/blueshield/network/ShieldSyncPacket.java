package com.example.blueshield.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Server -> client shield snapshot.
 *
 * @param shield current shield value
 * @param max    current shield maximum (depends on armor, toughness and Shield Boost)
 */
public record ShieldSyncPacket(float shield, float max) {

    public static void encode(ShieldSyncPacket message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.shield);
        buffer.writeFloat(message.max);
    }

    public static ShieldSyncPacket decode(FriendlyByteBuf buffer) {
        return new ShieldSyncPacket(buffer.readFloat(), buffer.readFloat());
    }
}
