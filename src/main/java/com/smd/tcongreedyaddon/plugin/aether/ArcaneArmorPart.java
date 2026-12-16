package com.smd.tcongreedyaddon.plugin.aether;

import c4.conarm.lib.armor.ArmorPart;
import c4.conarm.lib.materials.ArmorMaterialType;
import c4.conarm.lib.materials.CoreMaterialStats;
import c4.conarm.lib.materials.PlatesMaterialStats;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.traits.ITrait;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class ArcaneArmorPart extends ArmorPart {
    enum Role {
        BASE(ArmorMaterialType.CORE, ArcaneArmor.TRAIT_OTHER, null),
        CIRCLE(ArmorMaterialType.PLATES, ArcaneArmor.TRAIT_CIRCLE, "stat.tcongreedyaddon.arcane_circle.name"),
        CHAIN(ArmorMaterialType.TRIM, ArcaneArmor.TRAIT_CHAIN, "stat.tcongreedyaddon.arcane_chain.name");

        final String materialStat;
        final String traitKey;
        final String translationKey;

        Role(String materialStat, String traitKey, String translationKey) {
            this.materialStat = materialStat;
            this.traitKey = traitKey;
            this.translationKey = translationKey;
        }
    }

    final Role role;

    ArcaneArmorPart(int cost, EntityEquipmentSlot slot, Role role) {
        super(cost, slot);
        this.role = role;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public List<String> getTooltipTraitInfo(Material material) {
        List<ITrait> traits = ArcaneArmor.getExclusiveTraits(material, role.traitKey);
        if (traits.isEmpty()) {
            return Collections.emptyList();
        }
        StringBuilder line = new StringBuilder(material.getTextColor());
        for (int index = 0; index < traits.size(); index++) {
            if (index > 0) {
                line.append(", ");
            }
            line.append(traits.get(index).getLocalizedName());
        }
        return Collections.singletonList(line.toString());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public List<String> getTooltipStatsInfo(Material material) {
        List<String> lines = new ArrayList<>();
        lines.add("");
        lines.addAll(getMaterialStatsTooltip(material));
        return lines;
    }

    @SideOnly(Side.CLIENT)
    List<String> getMaterialStatsTooltip(Material material) {
        IMaterialStats stats = material.getStats(role.materialStat);
        String type = role.translationKey == null
                ? material.getStatsOrUnknown(role.materialStat).getLocalizedName() : I18n.format(role.translationKey);
        List<String> lines = new ArrayList<>();
        lines.add(TextFormatting.WHITE.toString() + TextFormatting.UNDERLINE + type);
        if (stats == null) {
            return lines;
        }
        lines.addAll(stats.getLocalizedInfo());
        if (stats instanceof CoreMaterialStats) {
            CoreMaterialStats core = (CoreMaterialStats) stats;
            Collections.replaceAll(lines, CoreMaterialStats.formatDefense(core.defense),
                    ArcaneArmor.formatArmor(core.defense * ArcaneArmor.MATERIAL_SCALE));
        }
        if (stats instanceof PlatesMaterialStats) {
            PlatesMaterialStats plating = (PlatesMaterialStats) stats;
            Collections.replaceAll(lines, PlatesMaterialStats.formatToughness(plating.toughness),
                    ArcaneArmor.formatToughness(plating.toughness * ArcaneArmor.MATERIAL_SCALE));
        }
        return lines;
    }
}
