package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.traits.conarm.TraitMistveil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import slimeknights.tconstruct.library.utils.TagUtil;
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
                    && TinkerUtil.getIndexInList(TagUtil.getTraitsTagList(armor), TraitMistveil.ARMOR_IDENTIFIER) >= 0) {
                return true;
            }
        }
        return false;
    }
}
