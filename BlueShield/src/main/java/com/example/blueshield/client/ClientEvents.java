package com.example.blueshield.client;

import com.example.blueshield.BlueShieldMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Clears the cached shield when leaving a world so a stale value can never leak into the next
 * world/server (the server sends a fresh snapshot on login anyway).
 */
@Mod.EventBusSubscriber(modid = BlueShieldMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientShieldData.reset();
    }
}
