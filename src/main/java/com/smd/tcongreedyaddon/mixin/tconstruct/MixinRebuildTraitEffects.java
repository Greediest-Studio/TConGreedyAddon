package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.tinkering.TinkersItem;
import slimeknights.tconstruct.library.utils.ToolBuilder;

@Mixin(value = ToolBuilder.class, remap = false)
abstract class MixinRebuildTraitEffects {
    @Inject(method = "rebuildTool(Lnet/minecraft/nbt/NBTTagCompound;Lslimeknights/tconstruct/library/tinkering/TinkersItem;)V", at = @At("HEAD"))
    private static void tcongreedyaddon$prepareRebuild(NBTTagCompound root, TinkersItem item, CallbackInfo ci) {
        ScriptTraitOptions.prepareRebuild(root, item.getRequiredComponents(), false);
    }

    @Inject(method = "rebuildTool(Lnet/minecraft/nbt/NBTTagCompound;Lslimeknights/tconstruct/library/tinkering/TinkersItem;Lnet/minecraft/nbt/NBTTagList;)V",
            at = @At("HEAD"), require = 0)
    private static void tcongreedyaddon$preparePartReplacement(NBTTagCompound root, TinkersItem item,
                                                               NBTTagList oldMaterialTraits, CallbackInfo ci) {
        ScriptTraitOptions.prepareRebuild(root, item.getRequiredComponents(), false);
    }
}
