package com.smd.tcongreedyaddon.mixin.tt2;

import com.smd.tcongreedyaddon.integration.tt2.StaffTemplateLimit;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.modifiers.IModifier;

@Pseudo
@Mixin(targets = "xy177.tt2.modifiers.ModCraftsmanStaffTemplate", remap = false)
abstract class MixinStaffTemplate {
    @Inject(method = "canApplyCustom", at = @At("HEAD"), cancellable = true, require = 1)
    private void tcongreedyaddon$checkTemplateLimit(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack != null && !StaffTemplateLimit.canApply(stack.getTagCompound())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "applyEffect", at = @At("HEAD"), require = 1)
    private void tcongreedyaddon$rememberTemplate(NBTTagCompound root, NBTTagCompound modifierTag, CallbackInfo ci) {
        StaffTemplateLimit.remember(root, ((IModifier) this).getIdentifier());
    }

    @Redirect(method = "applyEffect", at = @At(value = "INVOKE",
            target = "Lxy177/tt2/modifiers/ModCraftsmanStaffTemplate;apply(Lnet/minecraft/nbt/NBTTagCompound;)V"))
    private void tcongreedyaddon$skipAutomaticForestry(@Coerce Object forestry, NBTTagCompound root) {
        // Research already occupies the staff's only template.
    }
}
