package com.smd.tcongreedyaddon.mixin.vanilla;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.plugin.conarm.ConArmModule;
import com.smd.tcongreedyaddon.util.ArmorDamageCurve;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.ISpecialArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Apply before the default-priority GCT-Core trace so it wraps this operation.
@Mixin(value = ISpecialArmor.ArmorProperties.class, priority = 1100, remap = false)
abstract class MixinArmorDamageCurve {
    // Only replace the final ItemArmor wear pass. The first call handles special absorption.
    @WrapOperation(method = "applyArmor", at = @At(value = "INVOKE", remap = true, ordinal = 1,
            target = "Lnet/minecraft/item/ItemStack;damageItem(ILnet/minecraft/entity/EntityLivingBase;)V"), require = 1)
    private static void tcongreedyaddon$damageArmor(ItemStack stack, int amount, EntityLivingBase wearer,
            Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
        if (ArmorDamageCurve.isEnabled() && TConGreedyAddon.modulemanager.isModuleActive("conarm")
                && wearer instanceof EntityPlayer && !((EntityPlayer) wearer).capabilities.isCreativeMode
                && ConArmModule.damageArmor(stack, amount, (EntityPlayer) wearer, source)) {
            return;
        }
        original.call(stack, amount, wearer);
    }

    @WrapOperation(method = "applyArmor", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/util/CombatRules;getDamageAfterAbsorb(FFF)F"), require = 1)
    private static float tcongreedyaddon$compressArmorDamage(float damage, float armor, float toughness,
                                                             Operation<Float> original, EntityLivingBase wearer) {
        if (!ArmorDamageCurve.isEnabled()) {
            return original.call(damage, armor, toughness);
        }
        double health = (double) wearer.getMaxHealth() + wearer.getAbsorptionAmount();
        return ArmorDamageCurve.calculate(damage, armor, toughness, health);
    }

    // Forge skips CombatRules when the damage entering that step is nonpositive.
    @ModifyReturnValue(method = "applyArmor", at = @At("RETURN"), require = 1)
    private static float tcongreedyaddon$clampNonpositiveDamage(float damage) {
        return ArmorDamageCurve.isEnabled() ? Math.max(0, damage) : damage;
    }
}
