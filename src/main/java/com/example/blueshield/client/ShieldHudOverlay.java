package com.example.blueshield.client;

import com.example.blueshield.BlueShieldMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws the blue shield hearts one row above the vanilla health bar.
 *
 * <p><b>Why {@link RegisterGuiOverlaysEvent} instead of {@code RenderGuiOverlayEvent.Post}?</b>
 * Since 1.19 Forge exposes an ordered HUD overlay registry, and 1.20.1's {@link ForgeGui} tracks a
 * public {@code leftHeight} cursor. Registering <i>above</i> {@code player_health} and bumping
 * {@code leftHeight} makes the armor bar move up automatically; drawing from
 * {@code RenderGuiOverlayEvent.Post} would overpaint the armor row instead. This is the API Forge
 * recommends for HUD elements in 1.20.1 (the two events cover different use cases).</p>
 */
@Mod.EventBusSubscriber(modid = BlueShieldMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ShieldHudOverlay {

    private static final ResourceLocation HEART_BACKGROUND =
            new ResourceLocation(BlueShieldMod.MODID, "textures/gui/blue_heart_background.png");
    private static final ResourceLocation HEART_FULL =
            new ResourceLocation(BlueShieldMod.MODID, "textures/gui/blue_heart.png");
    private static final ResourceLocation HEART_HALF =
            new ResourceLocation(BlueShieldMod.MODID, "textures/gui/blue_heart_half.png");

    /** Vanilla hearts are 9x9 and placed every 8 pixels (they overlap by one pixel). */
    private static final int HEART_SIZE = 9;
    private static final int HEART_SPACING = 8;
    private static final int HEARTS_PER_ROW = 10;

    private ShieldHudOverlay() {
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "blue_hearts", ShieldHudOverlay::render);
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = gui.getMinecraft();
        if (minecraft.player == null || minecraft.options.hideGui || !gui.shouldDrawSurvivalElements()) {
            return;
        }

        float maxShield = ClientShieldData.getMax();
        if (maxShield <= 0.0F) {
            // No armor means no shield capacity: keep the HUD clean.
            return;
        }

        float shield = ClientShieldData.getShield();
        int totalHearts = Mth.ceil(maxShield / 2.0F);
        int rows = (totalHearts + HEARTS_PER_ROW - 1) / HEARTS_PER_ROW;
        // Mirrors vanilla's row compression for very large bars (3 rows use 9px spacing; more overlap).
        int rowHeight = Math.max(10 - (rows - 2), 3);

        int left = screenWidth / 2 - 91;
        int top = screenHeight - gui.leftHeight;

        gui.setupOverlayRenderState(true, false);

        for (int row = 0; row < rows; row++) {
            int y = top - row * rowHeight;
            for (int column = 0; column < HEARTS_PER_ROW; column++) {
                int index = row * HEARTS_PER_ROW + column;
                if (index >= totalHearts) {
                    break;
                }

                int x = left + column * HEART_SPACING;
                blit(graphics, HEART_BACKGROUND, x, y);

                float heartValue = shield - index * 2.0F;
                if (heartValue >= 2.0F) {
                    blit(graphics, HEART_FULL, x, y);
                } else if (heartValue >= 1.0F) {
                    blit(graphics, HEART_HALF, x, y);
                }
            }
        }

        // Reserve the space so the armor overlay (registered right after health) moves up.
        gui.leftHeight += rows * rowHeight + (rowHeight != 10 ? 10 - rowHeight : 0);
    }

    private static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y) {
        graphics.blit(texture, x, y, HEART_SIZE, HEART_SIZE, 0.0F, 0.0F,
                HEART_SIZE, HEART_SIZE, HEART_SIZE, HEART_SIZE);
    }
}
