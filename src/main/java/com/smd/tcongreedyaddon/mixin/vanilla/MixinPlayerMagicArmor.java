package com.smd.tcongreedyaddon.mixin.vanilla;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.util.MagicArmor;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.NonNullList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EntityPlayer.class, priority = 1100)
abstract class MixinPlayerMagicArmor {
    @WrapOperation(method = "damageEntity", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/common/ISpecialArmor$ArmorProperties;applyArmor(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/util/NonNullList;Lnet/minecraft/util/DamageSource;D)F"), require = 1)
    private float tcongreedyaddon$applyMagicArmor(EntityLivingBase wearer, NonNullList<ItemStack> armor,
            DamageSource source, double damage, Operation<Float> original) {
        if (MagicArmor.appliesTo(source)) {
            float reduced = MagicArmor.apply(wearer, source, (float) damage);
            if (reduced > 0 && source.isUnblockable()) {
                return original.call(wearer, armor, source, (double) reduced);
            }
            return reduced;
        }
        return original.call(wearer, armor, source, damage);
    }
}
