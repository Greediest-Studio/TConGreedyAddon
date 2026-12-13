package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.traits.conarm.TraitMistveil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import slimeknights.tconstruct.library.utils.TinkerUtil;

public final class MistveilVisibility {

    private MistveilVisibility() {
    }

    public static boolean canSeeInvisibleEntities(EntityPlayer player) {
        if (player == null) {
            return false;
        }

        for (ItemStack armor : player.getArmorInventoryList()) {
            if (!armor.isEmpty()
                    && armor.hasTagCompound()
                    && TinkerUtil.hasTrait(armor.getTagCompound(), TraitMistveil.ARMOR_IDENTIFIER)) {
                return true;
            }
        }
        return false;
    }
}
