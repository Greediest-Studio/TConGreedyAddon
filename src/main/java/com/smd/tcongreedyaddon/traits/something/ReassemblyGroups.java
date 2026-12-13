package com.smd.tcongreedyaddon.traits.something;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class ReassemblyGroups {
    public static final int GROUP_COUNT = 5;
    public static final int DRAW_SIZE = GROUP_COUNT * 2;
    private static final String DATA = "GreedyReassembly";
    private static final String GROUPS = "Groups";
    private static final String ACTIVE = "Active";

    private ReassemblyGroups() {}

    public static boolean hasTrait(ItemStack stack) {
        return stack.getItem() instanceof ToolCore && stack.hasTagCompound()
                && TinkerRegistry.getTrait(TraitConstructTechnologicalReassembly.ID) != null
                && TinkerUtil.hasTrait(stack.getTagCompound(), TraitConstructTechnologicalReassembly.ID);
    }

    public static ItemStack heldTool(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (hasTrait(main)) {
            return main;
        }
        ItemStack off = player.getHeldItemOffhand();
        return hasTrait(off) ? off : ItemStack.EMPTY;
    }

    public static List<String> draw(String[] configured, ItemStack tool, Random random) {
        Set<String> unique = new LinkedHashSet<>();
        for (String entry : configured) {
            String id = entry.trim();
            if (id.length() <= 128 && !TraitConstructTechnologicalReassembly.ID.equals(id) && !id.endsWith("_armor")
                    && TinkerRegistry.getTrait(id) != null && !TinkerUtil.hasTrait(tool.getTagCompound(), id)) {
                unique.add(id);
            }
        }
        if (unique.size() < DRAW_SIZE) {
            return Collections.emptyList();
        }
        List<String> shuffled = new ArrayList<>(unique);
        Collections.shuffle(shuffled, random);
        return new ArrayList<>(shuffled.subList(0, DRAW_SIZE));
    }

    public static void save(ItemStack stack, List<String> order) {
        NBTTagList traits = new NBTTagList();
        for (String id : order) {
            traits.appendTag(new NBTTagString(id));
        }
        NBTTagCompound data = new NBTTagCompound();
        data.setTag(GROUPS, traits);
        stack.getTagCompound().setTag(DATA, data);
    }

    public static ItemStack snapshot(ItemStack stack) {
        ItemStack copy = stack.copy();
        NBTTagList traits = TagUtil.getTraitsTagList(stack).copy();
        copy.getTagCompound().removeTag(DATA);
        TagUtil.setTraitsTagList(copy, traits);
        return copy;
    }

    public static int activeGroup(ItemStack stack) {
        return Math.floorMod(stack.getTagCompound().getCompoundTag(DATA).getInteger(ACTIVE), GROUP_COUNT);
    }

    public static List<ITrait> temporaryTraits(ItemStack stack, NBTTagList permanent) {
        if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey(DATA, TagUtil.TAG_TYPE_COMPOUND)
                || !hasTrait(stack)) {
            return Collections.emptyList();
        }
        NBTTagList groups = stack.getTagCompound().getCompoundTag(DATA).getTagList(GROUPS, TagUtil.TAG_TYPE_STRING);
        if (groups.tagCount() != DRAW_SIZE) {
            return Collections.emptyList();
        }
        int start = activeGroup(stack) * 2;
        List<ITrait> traits = new ArrayList<>(2);
        for (int i = start; i < start + 2; i++) {
            String id = groups.getStringTagAt(i);
            if (TraitConstructTechnologicalReassembly.ID.equals(id) || id.endsWith("_armor")
                    || TinkerUtil.getIndexInList(permanent, id) >= 0) {
                continue;
            }
            ITrait trait = TinkerRegistry.getTrait(id);
            if (trait != null && !traits.contains(trait)) {
                traits.add(trait);
            }
        }
        return traits;
    }

    public static void advance(ItemStack stack, EntityLivingBase attacker) {
        if (!(attacker instanceof EntityPlayer) || attacker.world.isRemote || TraitThermalCoating.isArcHit()
                || !hasTrait(stack)) {
            return;
        }
        NBTTagCompound data = stack.getTagCompound().getCompoundTag(DATA);
        if (data.getTagList(GROUPS, TagUtil.TAG_TYPE_STRING).tagCount() == DRAW_SIZE) {
            data.setInteger(ACTIVE, (activeGroup(stack) + 1) % GROUP_COUNT);
        }
    }
}
