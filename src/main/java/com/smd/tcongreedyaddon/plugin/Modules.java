package com.smd.tcongreedyaddon.plugin;

import com.smd.tcongreedyaddon.plugin.aether.AetherMagicArmorModule;
import com.smd.tcongreedyaddon.plugin.abyssalcraft.abyssalcraft;
import com.smd.tcongreedyaddon.plugin.conarm.ConArmModule;
import com.smd.tcongreedyaddon.plugin.fishingrod.fishingrod;
import com.smd.tcongreedyaddon.plugin.oldweapons.oldweapons;
import com.smd.tcongreedyaddon.plugin.reassembly.CombatTraitsModule;
import com.smd.tcongreedyaddon.plugin.solidarytinker.solidarytinker;
import com.smd.tcongreedyaddon.plugin.something.something;
import net.minecraftforge.fml.common.Loader;

public final class Modules {

    private Modules() {
    }

    public static void registerAll(ModuleManager manager) {
        if (Loader.isModLoaded("tconstruct")) {
            manager.registerModule(new oldweapons());
            manager.registerModule(new something());
            manager.registerModule(new solidarytinker());
            manager.registerModule(new fishingrod());
            manager.registerModule(new CombatTraitsModule());

            if (Loader.isModLoaded("conarm")) {
                manager.registerModule(new ConArmModule());
                if (Loader.isModLoaded("aether_legacy")) {
                    manager.registerModule(new AetherMagicArmorModule());
                }
            }

            if (Loader.isModLoaded("abyssalcraft")) {
                manager.registerModule(new abyssalcraft());
            }
        }
    }
}
