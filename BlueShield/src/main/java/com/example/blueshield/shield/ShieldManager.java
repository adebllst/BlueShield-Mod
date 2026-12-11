package com.example.blueshield.shield;

import com.example.blueshield.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side owner of all live shield values.
 *
 * <p>A {@link HashMap} keyed by player UUID is used instead of a capability because the value is
 * pure session state: it is written to the player's Forge persistent data on logout and read back
 * on login, and it is reset on respawn. This keeps the implementation small and avoids capability
 * clone/revive edge cases while still surviving relogs and dimension changes.</p>
 */
public final class ShieldManager {

    private static final Map<UUID, ShieldData> SHIELDS = new HashMap<>();

    private ShieldManager() {
    }

    /**
     * Returns the shield state for {@code player}, creating it from persistent data (or at full
     * capacity on a first join) when needed.
     */
    public static ShieldData getOrCreate(ServerPlayer player) {
        ShieldData existing = SHIELDS.get(player.getUUID());
        if (existing != null) {
            return existing;
        }

        float maxShield = ShieldData.computeMax(player);
        CompoundTag persisted = player.getPersistentData();
        float initial = maxShield;
        if (persisted.contains(ShieldData.NBT_SHIELD)) {
            initial = Mth.clamp(persisted.getFloat(ShieldData.NBT_SHIELD), 0.0F, maxShield);
        }

        ShieldData created = new ShieldData(initial, player.serverLevel().getGameTime());
        SHIELDS.put(player.getUUID(), created);
        return created;
    }

    /**
     * Runs once per player tick: clamps to the live maximum, applies the 10-second full refill and
     * pushes any change to the client.
     */
    public static void tick(ServerPlayer player) {
        ShieldData data = getOrCreate(player);
        float maxShield = ShieldData.computeMax(player);

        if (data.getShield() > maxShield) {
            // Equipment was removed (or an effect expired): never keep more than the new maximum.
            data.setShield(maxShield);
        } else if (data.getShield() < maxShield
                && player.serverLevel().getGameTime() - data.getLastDamageGameTime() >= ShieldData.REGEN_DELAY_TICKS) {
            data.setShield(maxShield);
        }

        syncIfChanged(player, data, maxShield);
    }

    /** Full shield after respawn, also clearing the out-of-combat timer. */
    public static void reset(ServerPlayer player) {
        ShieldData data = getOrCreate(player);
        float maxShield = ShieldData.computeMax(player);
        data.setShield(maxShield);
        data.setLastDamageGameTime(player.serverLevel().getGameTime());
        data.invalidateSync();
        persist(player, data);
        syncIfChanged(player, data, maxShield);
    }

    /** Saves the value into the player's persistent data and drops the live entry. */
    public static void saveAndForget(ServerPlayer player) {
        ShieldData data = SHIELDS.remove(player.getUUID());
        if (data != null) {
            persist(player, data);
        }
    }

    public static void syncIfChanged(ServerPlayer player, ShieldData data) {
        syncIfChanged(player, data, ShieldData.computeMax(player));
    }

    public static void syncIfChanged(ServerPlayer player, ShieldData data, float maxShield) {
        if (!data.needsSync(maxShield)) {
            return;
        }
        ModNetwork.sendShield(player, data.getShield(), maxShield);
        data.markSynced(maxShield);
    }

    /** Forces a packet even if the cached values look unchanged (login / respawn). */
    public static void forceSync(ServerPlayer player) {
        ShieldData data = getOrCreate(player);
        data.invalidateSync();
        syncIfChanged(player, data);
    }

    private static void persist(ServerPlayer player, ShieldData data) {
        player.getPersistentData().putFloat(ShieldData.NBT_SHIELD, data.getShield());
    }
}
