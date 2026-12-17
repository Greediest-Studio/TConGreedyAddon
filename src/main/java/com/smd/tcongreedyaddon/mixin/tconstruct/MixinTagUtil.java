package com.smd.tcongreedyaddon.mixin.tconstruct;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;

import java.util.List;

@Mixin(value = TagUtil.class, remap = false)
public abstract class MixinTagUtil {
    @Inject(method = "getTraitsTagList(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/nbt/NBTTagList;",
            at = @At("RETURN"), cancellable = true)
    private static void tcongreedyaddon$addTemporaryTraits(ItemStack stack, CallbackInfoReturnable<NBTTagList> cir) {
        List<ITrait> temporary = ReassemblyGroups.temporaryTraits(stack, cir.getReturnValue());
        if (!temporary.isEmpty()) {
            NBTTagList traits = cir.getReturnValue().copy();
            for (ITrait trait : temporary) {
                String id = trait.getIdentifier();
                if (ScriptTraitOptions.findHigherTrait(stack.getTagCompound(), id) == null) {
                    traits.appendTag(new NBTTagString(id));
                }
            }
            cir.setReturnValue(traits);
        }
    }
}
