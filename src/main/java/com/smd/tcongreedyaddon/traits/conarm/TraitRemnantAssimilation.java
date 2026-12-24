package com.smd.tcongreedyaddon.traits.conarm;

import c4.conarm.lib.armor.ArmorCore;
import c4.conarm.lib.traits.AbstractArmorTrait;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;

public final class TraitRemnantAssimilation extends AbstractArmorTrait {
    public static final String ID = "remnant_assimilation_armor";

    public TraitRemnantAssimilation() {
        super("remnant_assimilation", 0x786295);
    }

    public static boolean protects(Entity entity) {
        if (!(entity instanceof EntityPlayer)) {
            return false;
        }
        for (ItemStack armor : entity.getArmorInventoryList()) {
            if (armor.getItem() instanceof ArmorCore && !ToolHelper.isBroken(armor)
                    && TinkerUtil.getIndexInList(TagUtil.getTraitsTagList(armor), ID) >= 0) {
                return true;
            }
        }
        return false;
    }
}
