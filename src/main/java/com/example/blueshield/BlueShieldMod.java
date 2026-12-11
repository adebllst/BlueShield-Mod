package com.example.blueshield;

import com.example.blueshield.effect.ModEffects;
import com.example.blueshield.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Blue Shield entry point.
 *
 * <p>The mod keeps one shield value per player on the logical server, lets the shield absorb
 * incoming damage before health, and mirrors the value to the owning client for the HUD.</p>
 */
@Mod(BlueShieldMod.MODID)
public final class BlueShieldMod {

    /** Mod id. Must match {@code modId} in META-INF/mods.toml. */
    public static final String MODID = "blueshield";

    public static final Logger LOGGER = LogUtils.getLogger();

    public BlueShieldMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Mob effects are registry objects, so they are registered on the mod bus.
        ModEffects.MOB_EFFECTS.register(modEventBus);

        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        // Network channels must be created after registration and before players join.
        event.enqueueWork(ModNetwork::registerPackets);
    }
}
