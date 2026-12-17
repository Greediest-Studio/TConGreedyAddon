package com.smd.tcongreedyaddon.mixin.scripttrait;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.modifiers.IModifier;

import java.util.Set;

@Pseudo
@Mixin(targets = "xy177.tt2.init.TT2ModifierCrystalRecipes", remap = false)
abstract class MixinModifierCrystalRecipes {
    @Inject(method = "addCrystalMatch", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tcongreedyaddon$keepScriptRecipe(IModifier modifier, Set<String> registered, CallbackInfo ci) {
        if (ScriptTraitOptions.tablePermission(modifier) != null) {
            ci.cancel();
        }
    }
}
