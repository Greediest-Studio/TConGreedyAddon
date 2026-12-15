package com.smd.tcongreedyaddon.mixin.vanilla;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.util.ArmorDamageCurve;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityLivingBase.class)
abstract class MixinMonsterArmorDamageCurve {
    @WrapOperation(method = "applyArmorCalculations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/CombatRules;getDamageAfterAbsorb(FFF)F"), require = 1)
    private float tcongreedyaddon$compressMonsterArmorDamage(float damage, float armor, float toughness,
            Operation<Float> original, DamageSource source) {
        EntityLivingBase wearer = (EntityLivingBase) (Object) this;
        if (wearer instanceof EntityPlayer || !(source.getTrueSource() instanceof EntityPlayer)
                || !ArmorDamageCurve.isEnabled() || !wearer.isCreatureType(EnumCreatureType.MONSTER, false)) {
            return original.call(damage, armor, toughness);
        }
        double health = (double) wearer.getMaxHealth() + wearer.getAbsorptionAmount();
        return ArmorDamageCurve.calculateForMonster(damage, armor, toughness, health);
    }
}
