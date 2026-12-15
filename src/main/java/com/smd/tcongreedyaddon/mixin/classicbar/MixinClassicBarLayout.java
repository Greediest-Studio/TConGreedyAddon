package com.smd.tcongreedyaddon.mixin.classicbar;

import com.smd.tcongreedyaddon.client.MagicArmorBar;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tfar.classicbar.EventHandler;
import tfar.classicbar.overlays.IBarOverlay;

import java.util.List;
import java.util.Map;

@Mixin(value = EventHandler.class, remap = false)
abstract class MixinClassicBarLayout {
    @Shadow @Final private static List<IBarOverlay> combined;
    @Shadow @Final private static Map<String, Object> barOffsets;

    @Inject(method = "setup", at = @At("RETURN"), require = 1)
    private static void tcongreedyaddon$addMagicArmorBars(CallbackInfo ci) {
        MagicArmorBar.addToLayout(combined, barOffsets);
    }
}
