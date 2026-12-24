package com.smd.tcongreedyaddon.mixin.abyssalcraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.shinoow.abyssalcraft.common.entity.EntityRemnant;
import com.smd.tcongreedyaddon.plugin.abyssalcraft.AssimilatedRemnantMerchant;
import com.smd.tcongreedyaddon.traits.conarm.TraitRemnantAssimilation;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRemnant.class)
abstract class MixinEntityRemnant extends EntityMob {
    protected MixinEntityRemnant(World world) {
        super(world);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        super.setAttackTarget(TraitRemnantAssimilation.protects(target) ? null : target);
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
        if (!TraitRemnantAssimilation.protects(target)) {
            super.setRevengeTarget(target);
        }
    }

    @Inject(method = "onLivingUpdate", at = @At("HEAD"))
    private void tcongreedyaddon$dropProtectedTargets(CallbackInfo ci) {
        if (!world.isRemote) {
            if (TraitRemnantAssimilation.protects(getAttackTarget())) {
                setAttackTarget(null);
                getNavigator().clearPath();
            }
            if (TraitRemnantAssimilation.protects(getRevengeTarget())) {
                setRevengeTarget(null);
            }
        }
    }

    @WrapOperation(method = "setAttackAI", remap = false, at = @At(value = "NEW", remap = true,
            target = "(Lnet/minecraft/entity/EntityCreature;Ljava/lang/Class;Z)Lnet/minecraft/entity/ai/EntityAINearestAttackableTarget;"),
            require = 2)
    private EntityAINearestAttackableTarget<?> tcongreedyaddon$filterTargets(EntityCreature remnant,
            Class<? extends EntityLivingBase> targetClass, boolean checkSight,
            Operation<EntityAINearestAttackableTarget<?>> original) {
        return new EntityAINearestAttackableTarget<>(remnant, targetClass, 10, checkSight, false,
                target -> !TraitRemnantAssimilation.protects(target));
    }

    @WrapOperation(method = "attackEntityFrom", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/shinoow/abyssalcraft/common/entity/EntityRemnant;enrage(ZLnet/minecraft/entity/EntityLivingBase;)V"))
    private void tcongreedyaddon$skipGroupAnger(EntityRemnant remnant, boolean call, EntityLivingBase target,
            Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
        if (!TraitRemnantAssimilation.protects(source.getTrueSource())) {
            original.call(remnant, call, target);
        }
    }

    @WrapOperation(method = "attackEntityFrom", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/shinoow/abyssalcraft/common/entity/EntityRemnant;enrage(Z)V"), require = 2)
    private void tcongreedyaddon$skipAnger(EntityRemnant remnant, boolean call, Operation<Void> original,
            @Local(argsOnly = true) DamageSource source) {
        if (!TraitRemnantAssimilation.protects(source.getTrueSource())) {
            original.call(remnant, call);
        }
    }

    @WrapOperation(method = "attackEntityFrom", at = @At(value = "INVOKE",
            target = "Lcom/shinoow/abyssalcraft/common/entity/EntityRemnant;setAttackTarget(Lnet/minecraft/entity/EntityLivingBase;)V"))
    private void tcongreedyaddon$keepPreviousTarget(EntityRemnant remnant, EntityLivingBase target,
            Operation<Void> original) {
        if (!TraitRemnantAssimilation.protects(target)) {
            original.call(remnant, target);
        }
    }

    @Inject(method = "enrage(ZLnet/minecraft/entity/EntityLivingBase;)V", remap = false, cancellable = true, at = @At("HEAD"))
    private void tcongreedyaddon$ignoreProtectedEnemy(boolean call, EntityLivingBase enemy, CallbackInfo ci) {
        if (TraitRemnantAssimilation.protects(enemy)) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "processInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;displayVillagerTradeGui(Lnet/minecraft/entity/IMerchant;)V"))
    private void tcongreedyaddon$openDiscountedTrade(EntityPlayer player, IMerchant merchant, Operation<Void> original) {
        original.call(player, TraitRemnantAssimilation.protects(player)
                ? new AssimilatedRemnantMerchant(merchant) : merchant);
    }
}
