package com.smd.tcongreedyaddon.mixin.conarm;

import c4.conarm.common.armor.utils.ArmorHelper;
import c4.conarm.lib.tinkering.TinkersArmor;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.smd.tcongreedyaddon.plugin.conarm.ConArmModule;
import com.smd.tcongreedyaddon.util.ArmorDamageCurve;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ISpecialArmor.ArmorProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ArmorHelper.class, remap = false)
abstract class MixinArmorHelper {
    @ModifyReturnValue(method = "getPropertiesAfterAbsorb", at = @At("RETURN"), require = 1)
    private static ArmorProperties tcongreedyaddon$disableArmorAbsorption(ArmorProperties properties,
            ItemStack stack, double damage, float armor, float toughness, EntityEquipmentSlot slot) {
        if (!ArmorDamageCurve.isEnabled()) {
            return properties;
        }
        properties.AbsorbRatio = 0.0D;
        properties.Armor = armor;
        properties.Toughness = toughness;
        return properties;
    }

    @ModifyReturnValue(method = "getArmorAbilityLevel", at = @At("RETURN"), require = 1)
    private static double tcongreedyaddon$addAccessoryAbilityLevel(double level, EntityPlayer player,
            String identifier) {
        if (ConArmModule.isAbilityTickActive() || player == null || identifier == null) {
            return level;
        }
        return level + ConArmModule.getAccessoryAbilityLevel(player, identifier);
    }

    @WrapOperation(method = {
            "damageArmor(Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;ILnet/minecraft/entity/player/EntityPlayer;)V",
            "repairArmor(Lnet/minecraft/item/ItemStack;ILnet/minecraft/entity/player/EntityPlayer;)V"
    }, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/entity/EntityLiving;getSlotForItemStack(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/inventory/EntityEquipmentSlot;"), require = 2)
    private static EntityEquipmentSlot tcongreedyaddon$resolveArmorSlot(ItemStack stack,
            Operation<EntityEquipmentSlot> original) {
        if (stack.getItem() instanceof TinkersArmor) {
            return ((TinkersArmor) stack.getItem()).armorType;
        }
        return original.call(stack);
    }
}
