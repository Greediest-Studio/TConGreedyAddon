package com.smd.tcongreedyaddon.mixin.vanilla;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.util.ArmorDamageCurve;
import com.smd.tcongreedyaddon.util.MagicArmor;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityLivingBase.class)
abstract class MixinMonsterArmorDamageCurve {
    @Inject(method = "applyEntityAttributes", at = @At("TAIL"), require = 1)
    private void tcongreedyaddon$registerMagicArmor(CallbackInfo ci) {
        EntityLivingBase wearer = (EntityLivingBase) (Object) this;
        wearer.getAttributeMap().registerAttribute(MagicArmor.ARMOR);
        wearer.getAttributeMap().registerAttribute(MagicArmor.TOUGHNESS);
    }

    @Inject(method = "applyArmorCalculations", at = @At("HEAD"), cancellable = true, require = 1)
    private void tcongreedyaddon$applyMagicArmor(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        if (MagicArmor.appliesTo(source)) {
            cir.setReturnValue(MagicArmor.apply((EntityLivingBase) (Object) this, source, damage));
        }
    }

    @WrapOperation(method = "applyArmorCalculations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/CombatRules;getDamageAfterAbsorb(FFF)F"), require = 1)
    private float tcongreedyaddon$compressMonsterArmorDamage(float damage, float armor, float toughness,
            Operation<Float> original, DamageSource source) {
        EntityLivingBase wearer = (EntityLivingBase) (Object) this;
        if (!ArmorDamageCurve.isEnabled() || !ArmorDamageCurve.isPlayerAttackingMonster(wearer, source)) {
            return original.call(damage, armor, toughness);
        }
        double health = (double) wearer.getMaxHealth() + wearer.getAbsorptionAmount();
        return ArmorDamageCurve.calculateForMonster(damage, armor, toughness, health);
    }
}
