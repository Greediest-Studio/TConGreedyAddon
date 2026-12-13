package com.smd.tcongreedyaddon.plugin.reassembly;

import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Collections;
import java.util.List;

public final class ReassemblyMixinLoader implements ILateMixinLoader {
    @Override
    public List<String> getMixinConfigs() {
        return Collections.singletonList("mixins.tcongreedyaddon.tconstruct.json");
    }

    @Override
    public boolean shouldMixinConfigQueue(String config) {
        return Loader.isModLoaded("tconstruct");
    }
}
