package com.example.blueshield.network;

import com.example.blueshield.BlueShieldMod;
import com.example.blueshield.client.ClientShieldData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * Single channel used to push shield values from the server to the owning client.
 *
 * <p>The protocol version is intentionally fixed; bump it if the packet layout ever changes.</p>
 */
public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BlueShieldMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private ModNetwork() {
    }

    public static void registerPackets() {
        CHANNEL.messageBuilder(ShieldSyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ShieldSyncPacket::encode)
                .decoder(ShieldSyncPacket::decode)
                .consumerMainThread(ModNetwork::handleShieldSync)
                .add();
    }

    private static void handleShieldSync(ShieldSyncPacket packet, Supplier<NetworkEvent.Context> context) {
        // DistExecutor keeps the client-only class out of the dedicated server's class loader.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientShieldData.update(packet.shield(), packet.max()));
    }

    public static void sendShield(ServerPlayer player, float shield, float maxShield) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ShieldSyncPacket(shield, maxShield));
    }
}
