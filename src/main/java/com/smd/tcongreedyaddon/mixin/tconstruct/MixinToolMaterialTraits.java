package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tinkering.TinkersItem;

import java.util.List;

@Mixin(value = TinkersItem.class, remap = false)
abstract class MixinToolMaterialTraits {
    @Shadow @Final protected PartMaterialType[] requiredComponents;

    @Inject(method = "addMaterialTraits", at = @At("HEAD"), cancellable = true)
    private void tcongreedyaddon$applyMaterialTraits(NBTTagCompound root, List<Material> materials, CallbackInfo ci) {
        if (ScriptTraitOptions.applyMaterialTraits(root, materials, requiredComponents)) {
            ci.cancel();
        }
    }
}
