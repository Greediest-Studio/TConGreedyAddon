package com.smd.tcongreedyaddon.mixin.vanilla;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.util.ArmorDamageCurve;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.common.ISpecialArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Apply before the default-priority GCT-Core trace so it wraps this operation.
@Mixin(value = ISpecialArmor.ArmorProperties.class, priority = 1100, remap = false)
abstract class MixinArmorDamageCurve {
    @WrapOperation(method = "applyArmor", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/util/CombatRules;getDamageAfterAbsorb(FFF)F"), require = 1)
    private static float tcongreedyaddon$compressArmorDamage(float damage, float armor, float toughness,
                                                             Operation<Float> original, EntityLivingBase wearer) {
        double health = (double) wearer.getMaxHealth() + wearer.getAbsorptionAmount();
        return ArmorDamageCurve.calculate(damage, armor, toughness, health);
    }

    // Forge skips CombatRules when the damage entering that step is nonpositive.
    @ModifyReturnValue(method = "applyArmor", at = @At("RETURN"), require = 1)
    private static float tcongreedyaddon$clampNonpositiveDamage(float damage) {
        return Math.max(0, damage);
    }
}
