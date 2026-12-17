package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.TinkerGuiException;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;

@Mixin(value = Modifier.class, remap = false)
abstract class MixinModifierTraitPriority {
    @Inject(method = "canApply", at = @At("HEAD"))
    private void tcongreedyaddon$rejectLowerTrait(ItemStack stack, ItemStack original,
                                                  CallbackInfoReturnable<Boolean> cir) throws TinkerGuiException {
        Modifier modifier = (Modifier) (Object) this;
        String higher = ScriptTraitOptions.findHigherTrait(stack.getTagCompound(), modifier.getIdentifier());
        if (higher != null) {
            ITrait trait = TinkerRegistry.getTrait(higher);
            throw new TinkerGuiException(Util.translateFormatted("gui.error.incompatible_trait",
                    modifier.getLocalizedName(), trait == null ? higher : trait.getLocalizedName()));
        }
    }

    @WrapMethod(method = "apply(Lnet/minecraft/nbt/NBTTagCompound;)V")
    private void tcongreedyaddon$applyUnlessLower(NBTTagCompound root, Operation<Void> original) {
        String id = ((Modifier) (Object) this).getIdentifier();
        if (ScriptTraitOptions.findHigherTrait(root, id) != null) {
            return;
        }
        if (!ScriptTraitOptions.tracksSlots(id)) {
            original.call(root);
            return;
        }
        int before = TagUtil.getBaseModifiersUsed(root);
        original.call(root);
        int paid = TagUtil.getBaseModifiersUsed(root) - before;
        if (paid > 0) {
            ScriptTraitOptions.recordPaidSlots(root, id, paid);
        }
    }
}
