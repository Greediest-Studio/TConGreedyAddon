package com.smd.tcongreedyaddon.plugin.reassembly;

import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Arrays;
import java.util.List;

public final class ReassemblyMixinLoader implements ILateMixinLoader {
    @Override
    public List<String> getMixinConfigs() {
        return Arrays.asList("mixins.tcongreedyaddon.tconstruct.json", "mixins.tcongreedyaddon.conarm.json",
                "mixins.tcongreedyaddon.classicbar.json", "mixins.tcongreedyaddon.ffd.json",
                "mixins.tcongreedyaddon.scripttraits.json", "mixins.tcongreedyaddon.tt2.json",
                "mixins.tcongreedyaddon.tt2staff.json", "mixins.tcongreedyaddon.abyssalcraft.json");
    }

    @Override
    public boolean shouldMixinConfigQueue(String config) {
        switch (config) {
            case "mixins.tcongreedyaddon.scripttraits.json":
                return Loader.isModLoaded("contenttweaker") && Loader.isModLoaded("tconstruct");
            case "mixins.tcongreedyaddon.tt2.json":
                return Loader.isModLoaded("tt2") && Loader.isModLoaded("contenttweaker");
            case "mixins.tcongreedyaddon.tt2staff.json":
                return Loader.isModLoaded("tt2") && Loader.isModLoaded("tconstruct");
            case "mixins.tcongreedyaddon.ffd.json":
                return Loader.isModLoaded("farmers_future_delight") && Loader.isModLoaded("tconstruct");
            case "mixins.tcongreedyaddon.classicbar.json":
                return Loader.isModLoaded("classicbar");
            case "mixins.tcongreedyaddon.conarm.json":
                return Loader.isModLoaded("conarm");
            case "mixins.tcongreedyaddon.abyssalcraft.json":
                return Loader.isModLoaded("abyssalcraft") && Loader.isModLoaded("conarm")
                        && Loader.isModLoaded("tconstruct");
            default:
                return Loader.isModLoaded("tconstruct");
        }
    }
}
