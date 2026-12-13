package com.smd.tcongreedyaddon.plugin.conarm;

import c4.conarm.lib.ArmoryRegistry;
import com.smd.tcongreedyaddon.plugin.IModule;
import com.smd.tcongreedyaddon.traits.conarm.TraitMistveil;

public class ConArmModule implements IModule {

    public static TraitMistveil mistveil;

    @Override
    public String getModuleName() {
        return "conarm";
    }

    @Override
    public void preInit() {
        mistveil = new TraitMistveil();
        ArmoryRegistry.registerModifier(mistveil);
    }
}
