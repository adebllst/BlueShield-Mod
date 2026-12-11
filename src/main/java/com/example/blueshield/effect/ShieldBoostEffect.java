package com.example.blueshield.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Shield Boost.
 *
 * <p>Each level raises the shield maximum by 4 points (two blue hearts). The bonus is applied in
 * {@link com.example.blueshield.shield.ShieldData#computeMax(net.minecraft.world.entity.player.Player)}
 * instead of through an attribute modifier: adding armor here would also increase vanilla damage
 * reduction, which the shield is explicitly not supposed to grant.</p>
 *
 * <p>The effect intentionally has no tick behaviour; it only changes capacity.</p>
 */
public class ShieldBoostEffect extends MobEffect {

    public ShieldBoostEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x1A44C8);
    }
}
