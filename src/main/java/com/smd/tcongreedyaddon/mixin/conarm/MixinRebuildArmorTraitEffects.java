package com.smd.tcongreedyaddon.mixin.conarm;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import c4.conarm.lib.tinkering.TinkersArmor;
import c4.conarm.lib.tinkering.ArmorBuilder;

@Mixin(value = ArmorBuilder.class, remap = false)
abstract class MixinRebuildArmorTraitEffects {
    @Inject(method = "rebuildArmor(Lnet/minecraft/nbt/NBTTagCompound;Lc4/conarm/lib/tinkering/TinkersArmor;)V", at = @At("HEAD"))
    private static void tcongreedyaddon$prepareRebuild(NBTTagCompound root, TinkersArmor item, CallbackInfo ci) {
        ScriptTraitOptions.prepareRebuild(root, item.getRequiredComponents(), true);
    }
}
