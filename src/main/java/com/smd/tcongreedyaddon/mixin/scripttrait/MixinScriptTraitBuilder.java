package com.smd.tcongreedyaddon.mixin.scripttrait;

import com.smd.tcongreedyaddon.integration.crafttweaker.ScriptTraitOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.annotations.ZenProperty;

@Pseudo
@Mixin(targets = {
        "com.teamacronymcoders.contenttweaker.modules.tinkers.traits.CoTTraitBuilder",
        "c4.conarm.integrations.contenttweaker.traits.CoTArmorTraitBuilder",
        "com.xifeng.cot_complement.tool.ToolTraitBuilder",
        "com.xifeng.cot_complement.bow.cot.BowTraitBuilder"
}, remap = false)
abstract class MixinScriptTraitBuilder {
    @ZenProperty
    public boolean modifierTable;

    @ZenProperty
    public String[] lowerTrait = new String[0];

    @Inject(method = "register", at = @At("RETURN"), require = 1)
    private void tcongreedyaddon$registerOptions(CallbackInfoReturnable<Object> cir) {
        ScriptTraitOptions.register(cir.getReturnValue(), modifierTable, lowerTrait);
    }
}
