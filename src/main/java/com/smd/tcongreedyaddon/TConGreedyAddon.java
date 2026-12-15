package com.smd.tcongreedyaddon;

import com.smd.tcongreedyaddon.config.AddonConfig;
import com.smd.tcongreedyaddon.init.SoundsHandler;
import com.smd.tcongreedyaddon.traits.conarm.TraitThermalDefense;
import com.smd.tcongreedyaddon.client.AbyssalFluidModelRegistrar;
import com.smd.tcongreedyaddon.plugin.ModuleManager;
import com.smd.tcongreedyaddon.plugin.Modules;
import com.smd.tcongreedyaddon.plugin.WitherStormBridge;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.potion.Potion;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;

import com.smd.tcongreedyaddon.proxy.CommonProxy;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


@Mod.EventBusSubscriber
@Mod(name = Tags.MOD_NAME,
     modid = Tags.MOD_ID,
     version = Tags.VERSION,
     dependencies = "after:tconstruct;after:conarm;after:aether_legacy;after:witherstormmod",
     guiFactory = "com.smd.tcongreedyaddon.gui.TConGuiFactory")
public class TConGreedyAddon {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    public static Configuration config;

    public static ModuleManager modulemanager;

    @SidedProxy(serverSide = "com.smd.tcongreedyaddon.proxy.CommonProxy",
                clientSide = "com.smd.tcongreedyaddon.proxy.ClientProxy")

    public static CommonProxy proxy;

    public static final CreativeTabs TAB = new CreativeTabs(Tags.MOD_ID)
    {
        @Override
        public ItemStack createIcon()
        {
            return new ItemStack(Items.NETHER_STAR);
        }
    };

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {

        proxy.registerMaterialRenderers();

        AddonConfig files = new AddonConfig(event.getSuggestedConfigurationFile());
        config = files.general();

        modulemanager = new ModuleManager(config, files.baidu());

        Modules.registerAll(modulemanager);

        modulemanager.setupConfig();

        modulemanager.preInitActiveModules(event);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        modulemanager.initActiveModules(event);
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {

        modulemanager.postInitActiveModules(event);

        if(Loader.isModLoaded("tconstruct")) {
            proxy.registerBookData();
        }
        if (Loader.isModLoaded("witherstormmod")) {
            WitherStormBridge.register();
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        SoundsHandler.register(event.getRegistry());
    }

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        if (Loader.isModLoaded("conarm")) {
            event.getRegistry().register(TraitThermalDefense.ARMOR_BREAK);
        }
    }

    @SubscribeEvent
    public static void initItems(RegistryEvent.Register<Item> event) {
        TConGreedyAddon.modulemanager.initItems(event);
    }

    @SubscribeEvent
    public static void initRecipes(RegistryEvent.Register<IRecipe> event) {
        TConGreedyAddon.modulemanager.initRecipes(event);
    }

    @SubscribeEvent
    public static void initEntities(RegistryEvent.Register<EntityEntry> event) {
        TConGreedyAddon.modulemanager.initEntities(event);
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void registerModels(ModelRegistryEvent event) {
        TConGreedyAddon.modulemanager.onModelRegistry(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    @SideOnly(Side.CLIENT)
    public static void registerFluidModels(ModelRegistryEvent event) {
        if (modulemanager != null && modulemanager.isModuleActive("abyssalcraft")) {
            AbyssalFluidModelRegistrar.registerModels();
        }
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void registerFluidTextures(TextureStitchEvent.Pre event) {
        if (modulemanager != null && modulemanager.isModuleActive("abyssalcraft")) {
            event.getMap().registerSprite(com.smd.tcongreedyaddon.plugin.abyssalcraft.abyssalcraft.FLUID_STILL);
            event.getMap().registerSprite(com.smd.tcongreedyaddon.plugin.abyssalcraft.abyssalcraft.FLUID_FLOWING);
        }
    }
}
