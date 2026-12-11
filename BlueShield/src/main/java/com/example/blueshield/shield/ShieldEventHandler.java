package com.example.blueshield.shield;

import com.example.blueshield.BlueShieldMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side gameplay hooks.
 *
 * <p><b>Damage ordering (important for 1.20.1):</b> Forge fires {@link LivingHurtEvent} from
 * {@code LivingEntity#actuallyHurt}, i.e. <i>before</i> armor, enchantment and resistance
 * reduction. {@code event.getAmount()} is therefore raw incoming damage. The shield applies only
 * the Resistance effect itself and then leaves the overflow in the event; vanilla keeps processing
 * it afterwards (armor, enchantments, absorption, then health).</p>
 */
@Mod.EventBusSubscriber(modid = BlueShieldMod.MODID)
public final class ShieldEventHandler {

    /** Resistance reduces 20% per level, capped at 100%. */
    private static final float RESISTANCE_PER_LEVEL = 0.2F;

    private ShieldEventHandler() {
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }

        ShieldData data = ShieldManager.getOrCreate(player);
        // Any damage attempt resets the out-of-combat timer, even damage the shield can't absorb.
        data.setLastDamageGameTime(player.serverLevel().getGameTime());

        DamageSource source = event.getSource();
        // Void damage and /kill carry bypasses_invulnerability. They must hit health directly.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        float rawDamage = event.getAmount();
        if (rawDamage <= 0.0F) {
            return;
        }

        float resistance = resistanceFactor(player, source);
        float effectiveDamage = rawDamage * (1.0F - resistance);
        if (effectiveDamage <= 0.0F) {
            // Fully resisted by the Resistance effect: nothing for the shield to do.
            event.setAmount(0.0F);
            return;
        }

        float currentShield = data.getShield();
        float absorbed = Math.min(currentShield, effectiveDamage);
        float overflow = effectiveDamage - absorbed;
        data.setShield(currentShield - absorbed);

        if (overflow <= 0.0F) {
            // Fully absorbed. Forge skips the rest of actuallyHurt when the amount is <= 0, which
            // also means no armor durability loss and no hurt animation for a blocked hit.
            event.setAmount(0.0F);
        } else {
            // Vanilla will apply the Resistance effect again after this event. Divide it back out
            // so the health portion is not reduced twice by Resistance. Armor still applies to
            // that portion (armor protects health, not the shield), so the final health loss can
            // be lower than the raw overflow.
            event.setAmount(overflow / (1.0F - resistance));
        }

        ShieldManager.syncIfChanged(player, data);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (event.player instanceof ServerPlayer player) {
            ShieldManager.tick(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ShieldManager.getOrCreate(player);
            ShieldManager.forceSync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ShieldManager.saveAndForget(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ShieldManager.reset(player);
        }
    }

    private static float resistanceFactor(ServerPlayer player, DamageSource source) {
        // Match vanilla's getDamageAfterMagicAbsorb: these tags skip the Resistance effect.
        if (source.is(DamageTypeTags.BYPASSES_RESISTANCE) || source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            return 0.0F;
        }

        MobEffectInstance resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance == null) {
            return 0.0F;
        }

        return Math.min(1.0F, RESISTANCE_PER_LEVEL * (resistance.getAmplifier() + 1));
    }
}
