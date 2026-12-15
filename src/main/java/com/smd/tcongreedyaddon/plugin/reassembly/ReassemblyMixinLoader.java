package com.smd.tcongreedyaddon.plugin.reassembly;

import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Arrays;
import java.util.List;

public final class ReassemblyMixinLoader implements ILateMixinLoader {
    @Override
    public List<String> getMixinConfigs() {
        return Arrays.asList("mixins.tcongreedyaddon.tconstruct.json", "mixins.tcongreedyaddon.conarm.json");
    }

    @Override
    public boolean shouldMixinConfigQueue(String config) {
        return Loader.isModLoaded("mixins.tcongreedyaddon.conarm.json".equals(config) ? "conarm" : "tconstruct");
    }
}
