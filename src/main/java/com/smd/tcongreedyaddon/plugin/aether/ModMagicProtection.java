package com.smd.tcongreedyaddon.plugin.aether;

import c4.conarm.common.armor.modifiers.ModResistantType;
import com.smd.tcongreedyaddon.util.MagicArmor;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

final class ModMagicProtection extends ModResistantType {
    ModMagicProtection() {
        super("magic_resistant", 0xAA73DB, EnchantmentProtection.Type.ALL);
    }

    @Override
    public boolean canApplyCustom(ItemStack stack) {
        return stack.getItem() instanceof ArcaneArmor && super.canApplyCustom(stack);
    }

    @Override
    public float onHurt(ItemStack stack, EntityPlayer player, DamageSource source, float damage,
            float currentDamage, LivingHurtEvent event) {
        if (!(stack.getItem() instanceof ArcaneArmor) || !MagicArmor.appliesTo(source)) {
            return currentDamage;
        }
        return super.onHurt(stack, player, source, damage, currentDamage, event);
    }
}
