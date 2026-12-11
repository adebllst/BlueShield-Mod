package com.example.blueshield.effect;

import com.example.blueshield.shield.ShieldData;
import com.example.blueshield.shield.ShieldManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shield Regeneration.
 *
 * <p>Restores one shield point on the same cadence as vanilla Regeneration:
 * every {@code 50 >> amplifier} ticks (I: every 50 ticks, II: every 25 ticks, ...).
 * It works independently of the out-of-combat rule and never exceeds the current maximum.</p>
 */
public class ShieldRegenerationEffect extends MobEffect {

    public ShieldRegenerationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x2E6BFF);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        // Mob effects tick on both logical sides; the shield only exists on the server.
        if (entity.level().isClientSide()) {
            return;
        }
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }

        ShieldData data = ShieldManager.getOrCreate(player);
        float maxShield = ShieldData.computeMax(player);
        if (data.getShield() >= maxShield) {
            return;
        }

        data.setShield(Math.min(maxShield, data.getShield() + 1.0F));
        ShieldManager.syncIfChanged(player, data, maxShield);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        int interval = 50 >> amplifier;
        // interval <= 0 means "every tick", mirroring vanilla's regeneration overflow behaviour.
        return interval <= 0 || duration % interval == 0;
    }
}
