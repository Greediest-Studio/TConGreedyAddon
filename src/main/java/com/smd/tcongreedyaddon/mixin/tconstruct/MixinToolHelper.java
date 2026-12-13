package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.utils.ToolHelper;

@Mixin(value = ToolHelper.class, remap = false)
public abstract class MixinToolHelper {
    @Inject(method = "attackEntity(Lnet/minecraft/item/ItemStack;Lslimeknights/tconstruct/library/tools/ToolCore;Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Z)Z",
            at = @At("RETURN"))
    private static void tcongreedyaddon$advanceGroup(ItemStack stack, ToolCore tool, EntityLivingBase attacker,
            Entity target, Entity projectile, boolean applyCooldown, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            ReassemblyGroups.advance(stack, attacker);
        }
    }
}
