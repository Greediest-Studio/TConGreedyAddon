package com.smd.tcongreedyaddon.util;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

public final class ArmorDamageCurve {
    private ArmorDamageCurve() {}

    public static boolean isEnabled() {
        return TConGreedyAddon.modulemanager != null && TConGreedyAddon.modulemanager.isArmorDamageCurveEnabled();
    }

    public static boolean isPlayerAttackingMonster(EntityLivingBase target, DamageSource source) {
        return !(target instanceof EntityPlayer) && source.getTrueSource() instanceof EntityPlayer
                && target.isCreatureType(EnumCreatureType.MONSTER, false);
    }

    public static float calculate(float damage, float armor, float toughness, double health) {
        if (damage <= 0) {
            return 0;
        }
        if (armor <= 0) {
            return damage;
        }
        if (health <= 0) {
            return 0;
        }

        double alpha = armor / (armor + 20.0);
        double rho = alpha * clamp(toughness / health, 0, 2);
        double b0 = 0.35 + 0.65 / (1 + armor / 20.0);
        double q = 1 - 0.12 * rho / (1 + rho);
        double p = 1 / (1 + 0.6 * rho);
        double b = clamp(b0 * q, 0.20, 1);
        double s0 = 0.20 + 3.80 / (1 + armor / 40.0);
        double s = clamp(s0 * p, 0.18, 4);

        double limit = health * s / alpha;
        // Equivalent to b*D / (1 + b*D/limit), including at infinite input damage.
        float result = (float) (1 / (1 / (b * damage) + 1 / limit));
        // Keep finite hits below the asymptote even when float rounding reaches it.
        if (Float.isFinite(damage) && result >= limit) {
            return Math.max(0, Math.nextDown(result));
        }
        return result;
    }

    public static float calculateForMonster(float damage, float armor, float toughness, double health) {
        float compressed = calculate(damage, armor, toughness, health);
        if (armor <= 0 || health <= 0) {
            return compressed;
        }

        // Only the part above four health pools can pass through the compression limit.
        double overflow = Math.max(0, damage - 4.0 * health) * 0.01;
        return (float) Math.min(damage < 0 ? 0 : damage, compressed + overflow);
    }

    private static double clamp(double value, double min, double max) {
        return Math.min(Math.max(value, min), max);
    }
}
