package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import com.smd.tcongreedyaddon.integration.tt2.StaffTemplateLimit;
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
        tcongreedyaddon$prepareTool(root, item);
    }

    @Inject(method = "rebuildTool(Lnet/minecraft/nbt/NBTTagCompound;Lslimeknights/tconstruct/library/tinkering/TinkersItem;Lnet/minecraft/nbt/NBTTagList;)V",
            at = @At("HEAD"), require = 0)
    private static void tcongreedyaddon$preparePartReplacement(NBTTagCompound root, TinkersItem item,
                                                               NBTTagList oldMaterialTraits, CallbackInfo ci) {
        tcongreedyaddon$prepareTool(root, item);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void tcongreedyaddon$prepareTool(NBTTagCompound root, TinkersItem item) {
        if (StaffTemplateLimit.isStaff(item)) {
            StaffTemplateLimit.normalize(root);
        }
        ScriptTraitOptions.prepareRebuild(root, item.getRequiredComponents(), false);
    }
}
