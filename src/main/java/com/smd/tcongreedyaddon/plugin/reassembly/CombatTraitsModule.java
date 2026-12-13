package com.smd.tcongreedyaddon.plugin.reassembly;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.plugin.IModule;
import com.smd.tcongreedyaddon.plugin.ModuleConfig;
import com.smd.tcongreedyaddon.traits.something.CombatTraitNetwork;
import com.smd.tcongreedyaddon.traits.something.TraitConstructTechnologicalReassembly;
import com.smd.tcongreedyaddon.traits.something.TraitThermalCoating;
import net.minecraftforge.common.MinecraftForge;
import slimeknights.tconstruct.library.TinkerRegistry;

public final class CombatTraitsModule implements IModule {
    private static String[] traitPool = new String[0];

    @Override
    public String getModuleName() {
        return "combat_traits";
    }

    @Override
    public void setupModuleConfig(ModuleConfig config) {
        traitPool = config.stringList("reassemblyTraitPool", new String[0],
                "Trait IDs for Construct Technological Reassembly. At least ten distinct eligible IDs are required.");
    }

    public static String[] getTraitPool() {
        return traitPool;
    }

    @Override
    public void preInit() {
        CombatTraitNetwork.register();
        MinecraftForge.EVENT_BUS.register(new CombatTraitNetwork());
        TConGreedyAddon.proxy.registerCombatTraitClient();
    }

    @Override
    public void init() {
        TraitThermalCoating thermalCoating = new TraitThermalCoating();
        TinkerRegistry.addTrait(thermalCoating);
        TinkerRegistry.addTrait(new TraitConstructTechnologicalReassembly());
        MinecraftForge.EVENT_BUS.register(thermalCoating);
    }
}
