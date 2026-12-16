package com.smd.tcongreedyaddon.mixin.ffd;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.smd.tcongreedyaddon.tools.trident.TinkerTrident;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "xy177.farmersfuturedelight.client.FFDClientSwimmingHooks", remap = false)
abstract class MixinFFDTridentPose {
    @ModifyExpressionValue(method = "applyTridentPose", at = @At(value = "FIELD",
            target = "Lxy177/farmersfuturedelight/common/registry/FFDItems;TRIDENT:Lnet/minecraft/item/Item;"),
            require = 1)
    private static Item tcongreedyaddon$acceptTinkersTrident(Item original, ModelBiped model, float limbSwing,
            float limbSwingAmount, float ageInTicks, EntityPlayer player) {
        Item active = player.getActiveItemStack().getItem();
        return active instanceof TinkerTrident ? active : original;
    }
}
