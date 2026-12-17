package com.smd.tcongreedyaddon.integration.crafttweaker;

import c4.conarm.lib.ArmoryRegistry;
import c4.conarm.lib.tinkering.TinkersArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.fml.common.Loader;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.mantle.util.RecipeMatchRegistry;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.utils.ToolBuilder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ScriptTraitOptions {
    private static final String REMOVED = "TConGreedyRemovedMaterialTraits";
    private static final String SUPPRESSED = "TConGreedyLowerTraits";
    private static final String PAID_SLOTS = "TConGreedyTraitSlots";
    private static final Map<IModifier, Boolean> TABLE = new IdentityHashMap<>();
    private static final Map<String, Set<String>> LOWER = new HashMap<>();

    private ScriptTraitOptions() {}

    public static void register(Object representation, boolean modifierTable, String[] lowerTrait) {
        ITrait trait;
        try {
            trait = (ITrait) representation.getClass().getMethod("getTrait").invoke(representation);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read the registered script trait", e);
        }
        if (trait instanceof IModifier) {
            IModifier modifier = (IModifier) trait;
            Boolean previous = TABLE.put(modifier, modifierTable);
            if (modifierTable && !Boolean.TRUE.equals(previous) && Loader.isModLoaded("tt2")) {
                addCrystalRecipe(modifier);
            }
        }
        Set<String> ids = new HashSet<>();
        if (lowerTrait != null) {
            for (String id : lowerTrait) {
                if (id != null && !id.trim().isEmpty() && !trait.getIdentifier().equals(id.trim())) {
                    ids.add(id.trim());
                }
            }
        }
        if (ids.isEmpty()) {
            LOWER.remove(trait.getIdentifier());
        } else {
            LOWER.put(trait.getIdentifier(), ids);
        }
    }

    private static void addCrystalRecipe(IModifier modifier) {
        if (!(modifier instanceof RecipeMatchRegistry)) {
            return;
        }
        try {
            RecipeMatch match = (RecipeMatch) Class.forName("xy177.tt2.logic.ModifierCrystalRecipeMatch")
                    .getConstructor(String.class, boolean.class).newInstance(modifier.getIdentifier(), false);
            ((RecipeMatchRegistry) modifier).addRecipeMatch(match);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register a TT2 crystal recipe for " + modifier.getIdentifier(), e);
        }
    }

    public static Boolean tablePermission(IModifier modifier) {
        return TABLE.get(modifier);
    }

    public static IModifier resolveScriptModifier(ItemStack stack, String id) {
        if (TABLE.isEmpty()) {
            return null;
        }
        IModifier modifier = Loader.isModLoaded("conarm") && stack.getItem() instanceof TinkersArmor
                ? ArmoryRegistry.getArmorModifier(id) : TinkerRegistry.getModifier(id);
        return TABLE.containsKey(modifier) ? modifier : null;
    }

    public static boolean hasBaseModifier(NBTTagCompound root, String id) {
        return TinkerUtil.getIndexInList(TagUtil.getBaseModifiersTagList(root), id) >= 0;
    }

    public static void removeMaterialTrait(NBTTagCompound root, String id) {
        NBTTagList removed = root.getTagList(REMOVED, TagUtil.TAG_TYPE_STRING);
        if (TinkerUtil.getIndexInList(removed, id) < 0) {
            removed.appendTag(new NBTTagString(id));
            root.setTag(REMOVED, removed);
        }
        NBTTagList modifiers = TagUtil.getModifiersTagList(root);
        int index = TinkerUtil.getIndexInCompoundList(modifiers, id);
        if (index >= 0) {
            modifiers.removeTag(index);
        }
        NBTTagList traits = TagUtil.getTraitsTagList(root);
        index = TinkerUtil.getIndexInList(traits, id);
        if (index >= 0) {
            traits.removeTag(index);
        }
    }

    public static boolean isSuppressed(NBTTagCompound root, String id) {
        return root.hasKey(SUPPRESSED)
                && TinkerUtil.getIndexInList(root.getTagList(SUPPRESSED, TagUtil.TAG_TYPE_STRING), id) >= 0;
    }

    public static String findHigherTrait(NBTTagCompound root, String lower) {
        if (LOWER.isEmpty() || root == null) {
            return null;
        }
        NBTTagList active = TagUtil.getTraitsTagList(root);
        for (int i = 0; i < active.tagCount(); i++) {
            String higher = active.getStringTagAt(i);
            if (!higher.equals(lower) && LOWER.containsKey(higher)
                    && collectLowerTraits(Collections.singleton(higher)).contains(lower)) {
                return higher;
            }
        }
        return null;
    }

    public static boolean tracksSlots(String id) {
        return LOWER.values().stream().anyMatch(ids -> ids.contains(id));
    }

    public static void recordPaidSlots(NBTTagCompound root, String id, int paid) {
        NBTTagCompound tag = TinkerUtil.getModifierTag(root, id);
        if (!tag.getKeySet().isEmpty()) {
            tag.setInteger(PAID_SLOTS, tag.getInteger(PAID_SLOTS) + paid);
        }
    }

    private static int paidSlots(IModifier modifier, NBTTagCompound tag) {
        if (!tag.hasKey(PAID_SLOTS) && TABLE.containsKey(modifier) && !tag.getKeySet().isEmpty()) {
            // The script builders use the standard one-slot-per-level aspects.
            return Math.max(1, ModifierNBT.readTag(tag).level);
        }
        return tag.getInteger(PAID_SLOTS);
    }

    public static void prepareRebuild(NBTTagCompound root, List<PartMaterialType> components, boolean armor) {
        if (LOWER.isEmpty()) {
            return;
        }
        NBTTagList base = TagUtil.getBaseModifiersTagList(root);
        if (base.tagCount() == 0) {
            return;
        }
        Set<String> present = readIds(base);
        Set<String> removed = readIds(root.getTagList(REMOVED, TagUtil.TAG_TYPE_STRING));
        List<Material> materials = TinkerUtil.getMaterialsFromTagList(TagUtil.getBaseMaterialsTagList(root));
        for (int i = 0; i < components.size(); i++) {
            PartMaterialType component = components.get(i);
            Material material = i < materials.size() ? materials.get(i) : Material.UNKNOWN;
            if (!component.isValidMaterial(material)) {
                material = Material.UNKNOWN;
            }
            for (ITrait trait : component.getApplicableTraitsForMaterial(material)) {
                if (!removed.contains(trait.getIdentifier())) {
                    present.add(trait.getIdentifier());
                }
            }
        }
        Set<String> suppressed = collectLowerTraits(present);
        NBTTagList modifiers = TagUtil.getModifiersTagList(root);
        int refunded = 0;
        for (int i = base.tagCount() - 1; i >= 0; i--) {
            String id = base.getStringTagAt(i);
            if (!suppressed.contains(id)) {
                continue;
            }
            base.removeTag(i);
            int index = TinkerUtil.getIndexInCompoundList(modifiers, id);
            if (index >= 0) {
                IModifier modifier = armor ? ArmoryRegistry.getArmorModifier(id) : TinkerRegistry.getModifier(id);
                refunded += paidSlots(modifier, modifiers.getCompoundTagAt(index));
                modifiers.removeTag(index);
            }
        }
        if (refunded > 0) {
            TagUtil.setBaseModifiersUsed(root, Math.max(0, TagUtil.getBaseModifiersUsed(root) - refunded));
        }
    }

    private static Set<String> collectLowerTraits(Set<String> ids) {
        Set<String> lower = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>(ids);
        while (!pending.isEmpty()) {
            for (String id : LOWER.getOrDefault(pending.removeFirst(), Collections.emptySet())) {
                if (lower.add(id)) {
                    pending.addLast(id);
                }
            }
        }
        return lower;
    }

    public static boolean applyMaterialTraits(NBTTagCompound root, List<Material> materials,
                                             PartMaterialType[] components) {
        if (LOWER.isEmpty() && !root.hasKey(REMOVED) && !root.hasKey(SUPPRESSED)) {
            return false;
        }
        Set<String> removed = readIds(root.getTagList(REMOVED, TagUtil.TAG_TYPE_STRING));
        Set<String> present = readIds(TagUtil.getBaseModifiersTagList(root));
        int size = Math.min(components.length, materials.size());
        List<List<ITrait>> partTraits = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            List<ITrait> traits = new ArrayList<>();
            for (ITrait trait : components[i].getApplicableTraitsForMaterial(materials.get(i))) {
                if (!removed.contains(trait.getIdentifier())) {
                    traits.add(trait);
                    present.add(trait.getIdentifier());
                }
            }
            partTraits.add(traits);
        }
        Set<String> suppressed = collectLowerTraits(present);
        if (suppressed.isEmpty()) {
            root.removeTag(SUPPRESSED);
        } else {
            NBTTagList tags = new NBTTagList();
            List<String> sorted = new ArrayList<>(suppressed);
            Collections.sort(sorted);
            for (String id : sorted) {
                tags.appendTag(new NBTTagString(id));
            }
            root.setTag(SUPPRESSED, tags);
        }
        for (int i = 0; i < size; i++) {
            for (ITrait trait : partTraits.get(i)) {
                if (!suppressed.contains(trait.getIdentifier())) {
                    ToolBuilder.addTrait(root, trait, materials.get(i).materialTextColor);
                }
            }
        }
        return true;
    }

    private static Set<String> readIds(NBTTagList tags) {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < tags.tagCount(); i++) {
            ids.add(tags.getStringTagAt(i));
        }
        return ids;
    }
}
