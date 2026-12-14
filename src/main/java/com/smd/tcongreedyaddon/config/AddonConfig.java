package com.smd.tcongreedyaddon.config;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;

public final class AddonConfig {
    public static final String BAIDU_CATEGORY = "baidu_translate";
    private static final String LEGACY_CATEGORY = "something";
    private static final String APP_ID = "baiduAppId";
    private static final String APP_KEY = "baiduAppKey";

    private final Configuration general;
    private final Configuration baidu;

    public AddonConfig(File legacyFile) {
        File directory = new File(legacyFile.getParentFile(), "TconGreedyAddon");
        general = new Configuration(new File(directory, "general.cfg"));
        baidu = new Configuration(new File(directory, "baidu_translate.cfg"));

        boolean hasLegacy = legacyFile.isFile();
        migrateCredentials(general);

        if (hasLegacy) {
            Configuration legacy = new Configuration(legacyFile);
            migrateCredentials(legacy);
            for (String name : legacy.getCategoryNames()) {
                ConfigCategory target = general.getCategory(name);
                for (Map.Entry<String, Property> entry : legacy.getCategory(name).entrySet()) {
                    String key = entry.getKey();
                    if (!isLegacyCredential(name, key) && !target.containsKey(key)) {
                        target.put(key, entry.getValue());
                    }
                }
            }
        }
        appId(baidu);
        appKey(baidu);
        if (baidu.hasChanged()) {
            baidu.save();
        }

        if (sameValuesOnDisk(baidu)
                && (general.hasKey(LEGACY_CATEGORY, APP_ID) || general.hasKey(LEGACY_CATEGORY, APP_KEY))) {
            ConfigCategory category = general.getCategory(LEGACY_CATEGORY);
            category.remove(APP_ID);
            category.remove(APP_KEY);
            if (category.isEmpty() && category.getChildren().isEmpty()) {
                general.removeCategory(category);
            }
        }

        if (hasLegacy) {
            general.save();
            finishMigration(legacyFile);
        } else if (general.hasChanged()) {
            general.save();
        }
    }

    private void migrateCredentials(Configuration source) {
        for (String key : new String[] { APP_ID, APP_KEY }) {
            if (source.hasKey(LEGACY_CATEGORY, key) && !baidu.hasKey(BAIDU_CATEGORY, key)) {
                baidu.get(BAIDU_CATEGORY, key, "").set(source.getCategory(LEGACY_CATEGORY).get(key).getString());
            }
        }
    }

    private static boolean isLegacyCredential(String category, String key) {
        return LEGACY_CATEGORY.equals(category) && (APP_ID.equals(key) || APP_KEY.equals(key));
    }

    private void finishMigration(File legacyFile) {
        if (!sameValuesOnDisk(general) || !sameValuesOnDisk(baidu)) {
            TConGreedyAddon.LOGGER.warn("Configuration migration could not be verified. Keeping {}.", legacyFile.getName());
            return;
        }
        try {
            Files.deleteIfExists(legacyFile.toPath());
        } catch (IOException e) {
            TConGreedyAddon.LOGGER.warn("Could not remove migrated config {}.", legacyFile.getName(), e);
        }
    }

    private static boolean sameValuesOnDisk(Configuration expected) {
        Configuration saved = new Configuration(expected.getConfigFile());
        if (!expected.getCategoryNames().equals(saved.getCategoryNames())) {
            return false;
        }
        for (String name : expected.getCategoryNames()) {
            ConfigCategory original = expected.getCategory(name);
            ConfigCategory copy = saved.getCategory(name);
            if (!original.keySet().equals(copy.keySet())) {
                return false;
            }
            for (String key : original.keySet()) {
                Property first = original.get(key);
                Property second = copy.get(key);
                if (first.isList() != second.isList()
                        || (first.isList() ? !Arrays.equals(first.getStringList(), second.getStringList())
                                           : !first.getString().equals(second.getString()))) {
                    return false;
                }
            }
        }
        return true;
    }

    public Configuration general() {
        return general;
    }

    public Configuration baidu() {
        return baidu;
    }

    public static String appId(Configuration baidu) {
        return baidu.get(BAIDU_CATEGORY, APP_ID, "", "Baidu Translate APP ID").getString();
    }

    public static String appKey(Configuration baidu) {
        return baidu.get(BAIDU_CATEGORY, APP_KEY, "", "Baidu Translate APP Key").getString();
    }
}
