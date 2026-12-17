package com.smd.tcongreedyaddon.mixin.scripttrait;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.modifiers.IModifier;

@Pseudo
@Mixin(targets = "xy177.tt2.logic.ModifierWorktableLogic", remap = false)
abstract class MixinModifierWorktable {
    @Shadow private static void rebuild(ItemStack tool) {}
    @Shadow private static void clearHidden(ItemStack tool, String modifier) {}

    @Inject(method = "restoreVisualModifierForRebuild", at = @At("HEAD"), cancellable = true)
    private static void tcongreedyaddon$skipSuppressedTrait(ItemStack tool, String id,
                                                           CallbackInfoReturnable<Boolean> cir) {
        if (tool.getTagCompound() != null && ScriptTraitOptions.isSuppressed(tool.getTagCompound(), id)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getModifier(Lnet/minecraft/item/ItemStack;Ljava/lang/String;)Lslimeknights/tconstruct/library/modifiers/IModifier;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tcongreedyaddon$resolveScriptTrait(ItemStack tool, String id,
                                                          CallbackInfoReturnable<IModifier> cir) {
        IModifier modifier = ScriptTraitOptions.resolveScriptModifier(tool, id);
        if (modifier != null) {
            cir.setReturnValue(modifier);
        }
    }

    @Inject(method = {"isExtractableModifierCandidate", "isCrystalExtractable"}, at = @At("HEAD"),
            cancellable = true, require = 2)
    private static void tcongreedyaddon$allowScriptTrait(IModifier modifier, CallbackInfoReturnable<Boolean> cir) {
        Boolean allowed = ScriptTraitOptions.tablePermission(modifier);
        if (allowed != null) {
            cir.setReturnValue(allowed);
        }
    }

    @Inject(method = "action", at = @At("RETURN"), cancellable = true, require = 1)
    private static void tcongreedyaddon$blockDisabledTrait(@Coerce Object tile, ItemStack tool, String id,
                                                           CallbackInfoReturnable<Integer> cir) {
        IModifier modifier = ScriptTraitOptions.resolveScriptModifier(tool, id);
        if (Boolean.FALSE.equals(ScriptTraitOptions.tablePermission(modifier))) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "removeModifier", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tcongreedyaddon$removeMaterialTrait(ItemStack tool, String id, CallbackInfo ci) {
        if (tcongreedyaddon$removeNativeTrait(tool, id)) {
            ci.cancel();
        }
    }

    @Inject(method = "reduceModifier", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tcongreedyaddon$extractMaterialTrait(ItemStack tool, String id, int amount, CallbackInfo ci) {
        if (tcongreedyaddon$removeNativeTrait(tool, id)) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean tcongreedyaddon$removeNativeTrait(ItemStack tool, String id) {
        IModifier modifier = ScriptTraitOptions.resolveScriptModifier(tool, id);
        if (!Boolean.TRUE.equals(ScriptTraitOptions.tablePermission(modifier))
                || tool.getTagCompound() == null || ScriptTraitOptions.hasBaseModifier(tool.getTagCompound(), id)) {
            return false;
        }
        ScriptTraitOptions.removeMaterialTrait(tool.getTagCompound(), id);
        clearHidden(tool, id);
        rebuild(tool);
        return true;
    }
}
