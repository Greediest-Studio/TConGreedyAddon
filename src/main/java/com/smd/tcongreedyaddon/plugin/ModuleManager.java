package com.smd.tcongreedyaddon.plugin;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.config.AddonConfig;
import com.smd.tcongreedyaddon.plugin.something.something;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.relauncher.Side;

import java.util.*;

public class ModuleManager {
    private final Map<String, IModule> modules = new LinkedHashMap<>();
    private final Set<String> activeModules = new LinkedHashSet<>();
    private final Configuration config;
    private final Configuration baiduConfig;
    private boolean armorDamageCurveEnabled;
    private int armorStationColumns = 4;

    public ModuleManager(Configuration config, Configuration baiduConfig) {
        this.config = config;
        this.baiduConfig = baiduConfig;
    }

    public void registerModule(IModule module) {
        modules.put(module.getModuleName(), module);
    }

    public void setupConfig() {
        config.addCustomCategoryComment("modules", "Enable/disable integration modules");
        config.load();
        loadBaiduConfig();

        for (IModule module : modules.values()) {
            config.get("modules", module.getModuleName(), module.isEnabledByDefault(),
                    "Enable " + module.getModuleName() + " integration");
        }
        loadArmorConfig();
        for (IModule module : modules.values()) {
            module.setupModuleConfig(new ModuleConfig(module.getModuleName(), config));
        }
        if (config.hasChanged()) {
            config.save();
        }
    }

    public void reloadConfig() {
        config.load();
        loadBaiduConfig();
        loadArmorConfig();
        for (String name : activeModules) {
            IModule module = modules.get(name);
            if (module == null) {
                continue;
            }
            module.setupModuleConfig(new ModuleConfig(module.getModuleName(), config));
            module.onConfigReload();
        }
        if (config.hasChanged()) {
            config.save();
        }
    }

    public void preInitActiveModules(FMLPreInitializationEvent event) {
        List<IModule> sorted = new ArrayList<>(modules.values());
        sorted.sort(Comparator.comparingInt(IModule::priority).reversed());
        for (IModule module : sorted) {
            try {
                boolean enabled = config.get("modules", module.getModuleName(),
                        module.isEnabledByDefault()).getBoolean();
                if (enabled) {
                    module.setupModuleConfig(new ModuleConfig(module.getModuleName(), config));
                    module.preInit();
                    if (isClientSide()) {
                        module.preInitClient(event);
                    } else {
                        module.preInitServer(event);
                    }
                    activeModules.add(module.getModuleName());
                }
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to preInit module: {}", module.getModuleName(), e);
            }
        }
    }

    public void initActiveModules(FMLInitializationEvent event) {
        for (String name : activeModules) {
            IModule m = modules.get(name);
            try {
                m.init();
                if (isClientSide()) {
                    m.initClient(event);
                } else {
                    m.initServer(event);
                }
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to init module: {}", name, e);
            }
        }
        if (config.hasChanged()) {
            config.save();
        }
    }

    public void postInitActiveModules(FMLPostInitializationEvent event) {
        for (String name : activeModules) {
            IModule m = modules.get(name);
            try {
                m.postInit();
                if (isClientSide()) {
                    m.postInitClient(event);
                } else {
                    m.postInitServer(event);
                }
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to postInit module: {}", name, e);
            }
        }
        if (config.hasChanged()) {
            config.save();
        }
    }

    public void initItems(RegistryEvent.Register<Item> event) {
        for (String name : activeModules) {
            try {
                modules.get(name).initItems(event);
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to register items for module: {}", name, e);
            }
        }
    }

    public void initRecipes(RegistryEvent.Register<IRecipe> event) {
        for (String name : activeModules) {
            try {
                modules.get(name).initRecipes(event);
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to register recipes for module: {}", name, e);
            }
        }
    }

    public void initEntities(RegistryEvent.Register<EntityEntry> event) {
        for (String name : activeModules) {
            try {
                modules.get(name).initEntities(event);
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to register entities for module: {}", name, e);
            }
        }
    }

    public void onModelRegistry(ModelRegistryEvent event) {
        for (String name : activeModules) {
            try {
                modules.get(name).registerModels(event);
            } catch (Exception e) {
                TConGreedyAddon.LOGGER.error("Failed to register models for module: {}", name, e);
            }
        }
    }

    public boolean isModuleActive(String name) {
        return activeModules.contains(name);
    }

    private void loadArmorConfig() {
        if (modules.containsKey("conarm")) {
            armorStationColumns = config.getInt("columnsArmorStation", "armor", 4, 1, Integer.MAX_VALUE,
                    "Number of columns in the left-side item selector of the Armor Station and Armor Forge.");
        }
        armorDamageCurveEnabled = config.get("armor", "enableDamageCurve", true,
                "Enable the custom armor damage curve. Disabling the ConArm module also disables this curve.")
                .getBoolean() && (!modules.containsKey("conarm") || config.get("modules", "conarm", true).getBoolean());
    }

    public int getArmorStationColumns() {
        return armorStationColumns;
    }

    public boolean isArmorDamageCurveEnabled() {
        return armorDamageCurveEnabled && (!modules.containsKey("conarm") || isModuleActive("conarm"));
    }

    public Configuration getConfig() {
        return config;
    }

    public Configuration getBaiduConfig() {
        return baiduConfig;
    }

    private void loadBaiduConfig() {
        baiduConfig.load();
        something.baiduAppId = AddonConfig.appId(baiduConfig);
        something.baiduAppKey = AddonConfig.appKey(baiduConfig);
        if (baiduConfig.hasChanged()) {
            baiduConfig.save();
        }
    }

    private static boolean isClientSide() {
        return FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT;
    }
}
