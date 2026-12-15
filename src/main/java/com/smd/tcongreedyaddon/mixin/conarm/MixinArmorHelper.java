package com.smd.tcongreedyaddon.mixin.conarm;

import c4.conarm.common.armor.utils.ArmorHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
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
        // TinkersArmor subtracts the equipment's base stats before Forge adds these fields.
        // Forward the effective stats so Forge receives only their difference from the base.
        properties.AbsorbRatio = 0.0D;
        properties.Armor = armor;
        properties.Toughness = toughness;
        return properties;
    }
}
