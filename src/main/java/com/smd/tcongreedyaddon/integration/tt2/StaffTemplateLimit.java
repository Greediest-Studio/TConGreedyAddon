package com.smd.tcongreedyaddon.integration.tt2;

import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.utils.TagUtil;

public final class StaffTemplateLimit {
    private static final ResourceLocation STAFF = new ResourceLocation("tt2", "craftsman_staff");
    private static final String TEMPLATE = "TConGreedyStaffTemplate";
    private static final String FORESTRY = "tt2_craftsman_forestry";

    private StaffTemplateLimit() {}

    public static boolean isStaff(Item item) {
        return STAFF.equals(item.getRegistryName());
    }

    public static boolean canApply(NBTTagCompound root) {
        return root == null || firstTemplate(root).isEmpty();
    }

    public static void remember(NBTTagCompound root, String id) {
        if (!root.hasKey(TEMPLATE)) {
            root.setString(TEMPLATE, id);
        }
    }

    public static boolean needsMigration(NBTTagCompound root) {
        return root != null && !root.hasKey(TEMPLATE) && !firstTemplate(root).isEmpty();
    }

    public static boolean normalize(NBTTagCompound root) {
        String kept = firstTemplate(root);
        if (kept.isEmpty()) {
            return false;
        }
        remember(root, kept);
        boolean changed = false;
        NBTTagList base = TagUtil.getBaseModifiersTagList(root);
        for (int i = base.tagCount() - 1; i >= 0; i--) {
            if (isOtherTemplate(base.getStringTagAt(i), kept)) {
                base.removeTag(i);
                changed = true;
            }
        }
        NBTTagList modifiers = TagUtil.getModifiersTagList(root);
        for (int i = modifiers.tagCount() - 1; i >= 0; i--) {
            if (isOtherTemplate(ModifierNBT.readTag(modifiers.getCompoundTagAt(i)).identifier, kept)) {
                modifiers.removeTag(i);
                changed = true;
            }
        }
        NBTTagList hidden = TagUtil.getExtraTag(root).getCompoundTag("TT2ModifierWorktable")
                .getTagList("HiddenModifiers", TagUtil.TAG_TYPE_STRING);
        for (int i = hidden.tagCount() - 1; i >= 0; i--) {
            if (isOtherTemplate(hidden.getStringTagAt(i), kept)) {
                hidden.removeTag(i);
            }
        }
        return changed;
    }

    private static String firstTemplate(NBTTagCompound root) {
        String remembered = root.getString(TEMPLATE);
        if (!remembered.isEmpty()) {
            return remembered;
        }
        NBTTagList base = TagUtil.getBaseModifiersTagList(root);
        String first = "";
        for (int i = 0; i < base.tagCount(); i++) {
            String id = base.getStringTagAt(i);
            if (isTemplate(id)) {
                if (!FORESTRY.equals(id)) {
                    return id;
                }
                first = id;
            }
        }
        NBTTagList modifiers = TagUtil.getModifiersTagList(root);
        for (int i = 0; i < modifiers.tagCount(); i++) {
            String id = ModifierNBT.readTag(modifiers.getCompoundTagAt(i)).identifier;
            if (isTemplate(id)) {
                if (!FORESTRY.equals(id)) {
                    return id;
                }
                first = id;
            }
        }
        return first;
    }

    private static boolean isOtherTemplate(String id, String kept) {
        return !kept.equals(id) && isTemplate(id);
    }

    private static boolean isTemplate(String id) {
        return id.startsWith("tt2_craftsman_");
    }
}
