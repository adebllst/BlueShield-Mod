package com.example.blueshield.client;

/**
 * Client-side mirror of the local player's shield.
 *
 * <p>Only mutated from {@link com.example.blueshield.network.ModNetwork} on the client thread.
 * The HUD reads it every frame without allocating.</p>
 */
public final class ClientShieldData {

    private static float shield;
    private static float max;

    private ClientShieldData() {
    }

    public static void update(float newShield, float newMax) {
        shield = Math.max(0.0F, newShield);
        max = Math.max(0.0F, newMax);
    }

    public static void reset() {
        shield = 0.0F;
        max = 0.0F;
    }

    public static float getShield() {
        return shield;
    }

    public static float getMax() {
        return max;
    }
}
