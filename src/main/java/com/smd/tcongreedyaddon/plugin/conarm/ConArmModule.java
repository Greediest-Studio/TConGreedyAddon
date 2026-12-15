package com.smd.tcongreedyaddon.plugin.conarm;

import c4.conarm.common.armor.utils.ArmorHelper;
import c4.conarm.lib.ArmoryRegistry;
import c4.conarm.lib.armor.ArmorCore;
import c4.conarm.lib.tinkering.TinkersArmor;
import c4.conarm.lib.traits.IArmorTrait;
import com.smd.tcongreedyaddon.plugin.IModule;
import com.smd.tcongreedyaddon.traits.conarm.TraitMistveil;
import com.smd.tcongreedyaddon.traits.conarm.TraitReassemblyArmor;
import com.smd.tcongreedyaddon.traits.conarm.TraitThermalDefense;
import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import com.smd.tcongreedyaddon.traits.something.TraitConstructTechnologicalReassembly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.traits.ITrait;

import java.util.Map;
import java.util.function.BiFunction;

public class ConArmModule implements IModule {

    public static TraitMistveil mistveil;
    private static BiFunction<EntityPlayer, Map<String, Integer>, Map<String, Integer>> accessoryAbilities;

    public static void registerAccessoryAbilities(
            BiFunction<EntityPlayer, Map<String, Integer>, Map<String, Integer>> provider) {
        accessoryAbilities = provider;
    }

    public static Map<String, Integer> getTickAbilities(EntityPlayer player, Map<String, Integer> armorAbilities) {
        return accessoryAbilities == null ? armorAbilities : accessoryAbilities.apply(player, armorAbilities);
    }

    @Override
    public String getModuleName() {
        return "conarm";
    }

    @Override
    public void preInit() {
        mistveil = new TraitMistveil();
        ArmoryRegistry.registerModifier(mistveil);
        TraitThermalDefense thermalDefense = new TraitThermalDefense();
        TinkerRegistry.addTrait(thermalDefense);
        ArmoryRegistry.registerModifier(thermalDefense);

        // The combat traits module runs before this module and registers the tool trait.
        if (TinkerRegistry.getTrait(TraitConstructTechnologicalReassembly.ID) == null) {
            return;
        }
        TraitReassemblyArmor trait = new TraitReassemblyArmor();
        TinkerRegistry.addTrait(trait);
        ArmoryRegistry.registerModifier(trait);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public static boolean isArmor(ItemStack stack) {
        return stack.getItem() instanceof ArmorCore;
    }

    public static boolean damageArmor(ItemStack stack, int amount, EntityPlayer player, DamageSource source) {
        if (!(stack.getItem() instanceof TinkersArmor)) {
            return false;
        }
        ArmorHelper.damageArmor(stack, source, amount, player);
        return true;
    }

    public static boolean isArmorTrait(ITrait trait) {
        return trait instanceof IArmorTrait;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDamaged(LivingDamageEvent event) {
        if (!(event.getAmount() > 0) || !(event.getEntityLiving() instanceof EntityPlayer)
                || event.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        for (ItemStack armor : player.getArmorInventoryList()) {
            if (ReassemblyGroups.isReassemblyArmor(armor) && ReassemblyGroups.advanceGroup(armor)) {
                player.inventory.markDirty();
            }
        }
    }
}
