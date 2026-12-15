package com.smd.tcongreedyaddon.plugin.aether;

import c4.conarm.integrations.tinkertoolleveling.ModArmorLeveling;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;

final class ArcaneArmorLeveling {
    private ArcaneArmorLeveling() {}

    static void awardXp(ItemStack stack, EntityPlayer player, float damage) {
        ModArmorLeveling leveling = ModArmorLeveling.modArmorLeveling;
        if (leveling == null) {
            return;
        }

        NBTTagCompound tag = TagUtil.getTagSafe(stack);
        if (!TinkerUtil.hasModifier(tag, leveling.getModifierIdentifier())) {
            leveling.apply(tag);
        }
        // Use the same conversion as ModArmorLeveling.onHurt for damage this armor can block.
        int xp = MathHelper.clamp((int) (damage * ModArmorLeveling.damageToXP), 1, ModArmorLeveling.xpGainCap);
        leveling.addXp(stack, xp, player);
    }
}
