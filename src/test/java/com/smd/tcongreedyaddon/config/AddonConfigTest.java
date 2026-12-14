package com.smd.tcongreedyaddon.config;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.relauncher.FMLInjectionData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddonConfigTest {
    @TempDir
    Path directory;

    @Test
    void splitsLegacyConfigAndKeepsExistingNewValues() throws ReflectiveOperationException {
        Field gameDirectory = FMLInjectionData.class.getDeclaredField("minecraftHome");
        gameDirectory.setAccessible(true);
        Object previousDirectory = gameDirectory.get(null);
        gameDirectory.set(null, directory.toFile());
        try {
            File legacyFile = directory.resolve("config/tcongreedyaddon.cfg").toFile();
            Configuration legacy = new Configuration(legacyFile);
            legacy.get("something", "baiduAppId", "test-id");
            legacy.get("something", "baiduAppKey", "test-key");
            legacy.get("modules", "combat_traits", false);
            String[] pool = {"sharp", "thermal_coating"};
            legacy.get("combat_traits", "reassemblyTraitPool", pool);
            legacy.save();

            Path configDirectory = directory.resolve("config/TconGreedyAddon");
            Configuration baidu = new Configuration(configDirectory.resolve("baidu_translate.cfg").toFile());
            baidu.get(AddonConfig.BAIDU_CATEGORY, "baiduAppId", "updated-id");
            baidu.save();

            new AddonConfig(legacyFile);
            assertFalse(legacyFile.exists());
            AddonConfig reopened = new AddonConfig(legacyFile);
            assertEquals(configDirectory.resolve("general.cfg").toFile(), reopened.general().getConfigFile());
            assertTrue(reopened.general().hasKey("modules", "combat_traits"));
            assertFalse(reopened.general().get("modules", "combat_traits", true).getBoolean());
            assertArrayEquals(pool, reopened.general().get("combat_traits", "reassemblyTraitPool", new String[0]).getStringList());
            assertFalse(reopened.general().hasKey("something", "baiduAppId"));
            assertFalse(reopened.general().hasKey("something", "baiduAppKey"));
            assertEquals("updated-id", AddonConfig.appId(reopened.baidu()));
            assertEquals("test-key", AddonConfig.appKey(reopened.baidu()));
        } finally {
            gameDirectory.set(null, previousDirectory);
        }
    }
}
