package com.smd.tcongreedyaddon.mixin.ffd;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.smd.tcongreedyaddon.tools.trident.TinkerTrident;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "xy177.farmersfuturedelight.client.ClientEventHandler", remap = false)
abstract class MixinFFDTridentHand {
    @ModifyExpressionValue(method = "renderChargingTrident", at = @At(value = "FIELD",
            target = "Lxy177/farmersfuturedelight/common/registry/FFDItems;TRIDENT:Lnet/minecraft/item/Item;"),
            require = 1)
    private static Item tcongreedyaddon$acceptTinkersTrident(Item original, RenderSpecificHandEvent event) {
        Item held = event.getItemStack().getItem();
        return held instanceof TinkerTrident ? held : original;
    }
}
