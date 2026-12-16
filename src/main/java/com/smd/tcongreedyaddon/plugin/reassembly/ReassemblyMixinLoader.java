package com.smd.tcongreedyaddon.plugin.reassembly;

import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Arrays;
import java.util.List;

public final class ReassemblyMixinLoader implements ILateMixinLoader {
    @Override
    public List<String> getMixinConfigs() {
        return Arrays.asList("mixins.tcongreedyaddon.tconstruct.json", "mixins.tcongreedyaddon.conarm.json",
                "mixins.tcongreedyaddon.classicbar.json", "mixins.tcongreedyaddon.ffd.json");
    }

    @Override
    public boolean shouldMixinConfigQueue(String config) {
        switch (config) {
            case "mixins.tcongreedyaddon.ffd.json":
                return Loader.isModLoaded("farmers_future_delight") && Loader.isModLoaded("tconstruct");
            case "mixins.tcongreedyaddon.classicbar.json":
                return Loader.isModLoaded("classicbar");
            case "mixins.tcongreedyaddon.conarm.json":
                return Loader.isModLoaded("conarm");
            default:
                return Loader.isModLoaded("tconstruct");
        }
    }
}
