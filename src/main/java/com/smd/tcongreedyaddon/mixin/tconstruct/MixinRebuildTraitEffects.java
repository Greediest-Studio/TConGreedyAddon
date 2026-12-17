package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.library.modifiers.IModifier;

@Pseudo
@Mixin(targets = {
        "slimeknights.tconstruct.library.utils.ToolBuilder",
        "c4.conarm.lib.tinkering.ArmorBuilder"
}, remap = false)
abstract class MixinRebuildTraitEffects {
    @WrapOperation(method = {"rebuildTool", "rebuildArmor"}, at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/modifiers/IModifier;applyEffect(Lnet/minecraft/nbt/NBTTagCompound;Lnet/minecraft/nbt/NBTTagCompound;)V"), require = 1)
    private static void tcongreedyaddon$skipLowerTrait(IModifier modifier, NBTTagCompound root,
                                                     NBTTagCompound tag, Operation<Void> original) {
        if (ScriptTraitOptions.isSuppressed(root, modifier.getIdentifier())) {
            ScriptTraitOptions.discardLowerModifier(modifier, root, tag);
            return;
        }
        original.call(modifier, root, tag);
    }

    @WrapOperation(method = {"rebuildTool", "rebuildArmor"}, at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/utils/TagUtil;getBaseModifiersUsed(Lnet/minecraft/nbt/NBTTagCompound;)I"),
            require = 1)
    private static int tcongreedyaddon$removeLowerBaseModifiers(NBTTagCompound root, Operation<Integer> original) {
        ScriptTraitOptions.finishRebuild(root);
        return original.call(root);
    }
}
