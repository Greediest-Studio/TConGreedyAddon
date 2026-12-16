package com.smd.tcongreedyaddon.util;

import com.smd.tcongreedyaddon.Tags;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.CombatRules;
import net.minecraft.util.DamageSource;

public final class MagicArmor {
    public static final IAttribute ARMOR = new RangedAttribute(
            null, Tags.MOD_ID + ".magic_armor", 0, 0, Float.MAX_VALUE).setShouldWatch(true);
    public static final IAttribute TOUGHNESS = new RangedAttribute(
            null, Tags.MOD_ID + ".magic_toughness", 0, 0, Float.MAX_VALUE).setShouldWatch(true);

    private static PlayerEquipment playerEquipment;

    private MagicArmor() {}

    public interface PlayerEquipment {
        void refreshAttributes(EntityPlayer player);
        DefenseChanges modifyDefense(EntityPlayer player, DamageSource source, float damage);
        void damageEquipment(EntityPlayer player, DamageSource source, float incomingDamage);
    }

    public static final class DefenseChanges {
        public final double armor;
        public final double toughness;

        public DefenseChanges(double armor, double toughness) {
            this.armor = armor;
            this.toughness = toughness;
        }
    }

    public static void registerPlayerEquipment(PlayerEquipment equipment) {
        playerEquipment = equipment;
    }

    public static boolean isEnabled() {
        return playerEquipment != null;
    }

    public static boolean appliesTo(DamageSource source) {
        return isEnabled()
                && !source.isDamageAbsolute()
                && (source.isMagicDamage() || source.isFireDamage() || source.isExplosion())
                && source.getTrueSource() instanceof EntityLivingBase;
    }

    public static float apply(EntityLivingBase wearer, DamageSource source, float damage) {
        if (damage <= 0 || !appliesTo(source)) {
            return Math.max(0, damage);
        }
        PlayerEquipment equipment = playerEquipment;
        EntityPlayer player = equipment != null && wearer instanceof EntityPlayer && !wearer.world.isRemote
                ? (EntityPlayer) wearer : null;
        if (player != null) {
            equipment.refreshAttributes(player);
        }
        DefenseChanges changes = player == null ? null : equipment.modifyDefense(player, source, damage);
        float armor = value(wearer, ARMOR, changes == null ? 0 : changes.armor);
        if (armor <= 0) {
            return damage;
        }
        float toughness = value(wearer, TOUGHNESS, changes == null ? 0 : changes.toughness);
        float result = calculate(wearer, source, damage, armor, toughness);
        if (player != null && !player.capabilities.isCreativeMode && result < damage) {
            equipment.damageEquipment(player, source, damage);
        }
        return result;
    }

    private static float calculate(EntityLivingBase wearer, DamageSource source, float damage,
            float armor, float toughness) {
        if (ArmorDamageCurve.isEnabled()) {
            double health = (double) wearer.getMaxHealth() + wearer.getAbsorptionAmount();
            if (wearer instanceof EntityPlayer) {
                return ArmorDamageCurve.calculate(damage, armor, toughness, health);
            }
            if (ArmorDamageCurve.isPlayerAttackingMonster(wearer, source)) {
                return ArmorDamageCurve.calculateForMonster(damage, armor, toughness, health);
            }
        }
        return Math.max(0, CombatRules.getDamageAfterAbsorb(damage, armor, toughness));
    }

    private static float value(EntityLivingBase wearer, IAttribute attribute, double adjustment) {
        IAttributeInstance instance = wearer.getEntityAttribute(attribute);
        if (instance == null) {
            return 0;
        }
        if (adjustment == 0) {
            return (float) instance.getAttributeValue();
        }
        // Apply the hit-specific adjustment as an additive modifier without changing the synced attribute.
        double base = instance.getBaseValue() + adjustment;
        for (AttributeModifier modifier : instance.getModifiersByOperation(0)) {
            base += modifier.getAmount();
        }
        double value = base;
        for (AttributeModifier modifier : instance.getModifiersByOperation(1)) {
            value += base * modifier.getAmount();
        }
        for (AttributeModifier modifier : instance.getModifiersByOperation(2)) {
            value *= 1 + modifier.getAmount();
        }
        return (float) attribute.clampValue(value);
    }
}
