package com.example.blueshield.shield;

import com.example.blueshield.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player shield state plus the (always live) capacity formula.
 *
 * <p>Capacity is not stored: it is recomputed from the player's current attributes and effects so
 * that equipment changes are reflected immediately.</p>
 *
 * <p>This object is only ever touched from the logical server thread. The client keeps a separate
 * read-only copy in {@link com.example.blueshield.client.ClientShieldData}.</p>
 */
public final class ShieldData {

    /** Ticks without damage before the shield refills completely (10 seconds). */
    public static final int REGEN_DELAY_TICKS = 200;

    /** Extra shield capacity per level of Shield Boost. */
    public static final float SHIELD_PER_BOOST_LEVEL = 4.0F;

    /** NBT key used to persist the current shield across logout/login. */
    public static final String NBT_SHIELD = "blueshield:shield";

    private float shield;
    private long lastDamageGameTime;

    // Last values sent to the owning client; NaN forces the next sync.
    private float lastSyncedShield = Float.NaN;
    private float lastSyncedMax = Float.NaN;

    public ShieldData(float shield, long lastDamageGameTime) {
        this.shield = Math.max(0.0F, shield);
        this.lastDamageGameTime = lastDamageGameTime;
    }

    /**
     * {@code armor + 2 * armor toughness + 4 * shield boost level}.
     *
     * <p>Armor and toughness are read as attribute values, which include attribute modifiers from
     * equipment, potions and other mods.</p>
     */
    public static float computeMax(Player player) {
        double armor = player.getAttributeValue(Attributes.ARMOR);
        double toughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        MobEffectInstance boost = player.getEffect(ModEffects.SHIELD_BOOST.get());
        int boostLevel = boost == null ? 0 : boost.getAmplifier() + 1;

        double max = armor + 2.0D * toughness + boostLevel * SHIELD_PER_BOOST_LEVEL;
        return (float) Math.max(0.0D, max);
    }

    public float getShield() {
        return shield;
    }

    public void setShield(float value) {
        this.shield = Math.max(0.0F, value);
    }

    public long getLastDamageGameTime() {
        return lastDamageGameTime;
    }

    public void setLastDamageGameTime(long gameTime) {
        this.lastDamageGameTime = gameTime;
    }

    public boolean needsSync(float maxShield) {
        return Float.isNaN(lastSyncedShield)
                || Float.isNaN(lastSyncedMax)
                || Math.abs(lastSyncedShield - shield) > 1.0E-4F
                || Math.abs(lastSyncedMax - maxShield) > 1.0E-4F;
    }

    public void markSynced(float maxShield) {
        this.lastSyncedShield = shield;
        this.lastSyncedMax = maxShield;
    }

    public void invalidateSync() {
        this.lastSyncedShield = Float.NaN;
        this.lastSyncedMax = Float.NaN;
    }
}
