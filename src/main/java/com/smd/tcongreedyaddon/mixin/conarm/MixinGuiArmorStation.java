package com.smd.tcongreedyaddon.mixin.conarm;

import c4.conarm.client.gui.GuiArmorStation;
import com.smd.tcongreedyaddon.TConGreedyAddon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = GuiArmorStation.class, remap = false)
abstract class MixinGuiArmorStation {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lc4/conarm/client/gui/GuiButtonsArmorStation;<init>(Lc4/conarm/client/gui/GuiArmorStation;Lnet/minecraft/inventory/Container;I)V"),
            index = 2, require = 1)
    private static int tcongreedyaddon$configureColumns(int originalColumns) {
        return TConGreedyAddon.modulemanager == null ? originalColumns
                : TConGreedyAddon.modulemanager.getArmorStationColumns();
    }
}
