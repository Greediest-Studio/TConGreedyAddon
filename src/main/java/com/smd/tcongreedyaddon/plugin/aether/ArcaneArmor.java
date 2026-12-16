package com.smd.tcongreedyaddon.plugin.aether;

import c4.conarm.common.armor.utils.ArmorHelper;
import c4.conarm.lib.armor.ArmorCore;
import c4.conarm.lib.armor.ArmorNBT;
import c4.conarm.lib.armor.ArmorPart;
import c4.conarm.lib.materials.ArmorMaterialType;
import com.gildedgames.the_aether.api.accessories.AccessoryType;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.smd.tcongreedyaddon.Tags;
import net.minecraft.block.BlockDispenser;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.library.Util;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.library.utils.TooltipBuilder;

import java.util.List;
import java.util.Locale;

public final class ArcaneArmor extends ArmorCore {
    static final float MATERIAL_SCALE = 0.8F;

    final AccessoryType accessoryType;
    final int accessorySlot;

    ArcaneArmor(String name, EntityEquipmentSlot armorSlot, AccessoryType accessoryType, int accessorySlot,
            ArmorPart core, ArmorPart circle, ArmorPart chain) {
        super(armorSlot, name, ArmorMaterialType.core(core));
        requiredComponents[1] = ArmorMaterialType.plating(circle);
        requiredComponents[2] = ArmorMaterialType.trim(chain);
        this.accessoryType = accessoryType;
        this.accessorySlot = accessorySlot;
        setRegistryName(Tags.MOD_ID, name);
        setTranslationKey(Tags.MOD_ID + "." + name);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this, new BehaviorDefaultDispenseItem());
    }

    @Override
    protected ArmorNBT buildTagData(List<Material> materials) {
        ArmorNBT stats = super.buildTagData(materials);
        stats.defense *= MATERIAL_SCALE;
        stats.toughness *= MATERIAL_SCALE;
        return stats;
    }

    float magicArmor(ItemStack stack) {
        return ArmorHelper.getArmor(stack, armorType.getIndex());
    }

    float magicToughness(ItemStack stack) {
        return ArmorHelper.getToughness(stack);
    }

    int armorSlot() {
        return armorType.getIndex();
    }

    void tickAccessory(EntityPlayer player, ItemStack stack) {
        super.onArmorTick(player.world, player, stack);
    }

    void wear(EntityPlayer player, ItemStack stack, DamageSource source, int incomingDamage) {
        super.damageArmor(player, stack, source, incomingDamage, armorType.getIndex());
    }

    @Override
    protected int calculateRepairAmount(List<Material> materials, NonNullList<ItemStack> repairItems,
            EntityEquipmentSlot slot) {
        return super.calculateRepairAmount(materials, repairItems, armorType);
    }

    @Override
    public int getMetadata(ItemStack stack) {
        // Aether looks up non-damageable accessories by metadata, so unbreakable damaged pieces must report meta 0.
        return stack.isItemStackDamageable() ? super.getMetadata(stack) : 0;
    }

    @Override
    public boolean isValidArmor(ItemStack stack, EntityEquipmentSlot slot, Entity entity) {
        return false;
    }

    @Override
    public EntityEquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EntityEquipmentSlot.MAINHAND;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    @Override
    public ArmorProperties getProperties(EntityLivingBase wearer, ItemStack stack, DamageSource source,
            double damage, int slot) {
        return new ArmorProperties(0, 0, 0);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack stack, int slot) {
        return 0;
    }

    @Override
    public void damageArmor(EntityLivingBase wearer, ItemStack stack, DamageSource source, int damage, int slot) {
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World world, List<String> lines, ITooltipFlag flag) {
        if (Util.isCtrlKeyDown()) {
            getTooltipComponents(stack, lines);
        } else if (Util.isShiftKeyDown()) {
            getTooltipDetailed(stack, lines);
        } else {
            super.addInformation(stack, world, lines, flag);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getTooltipComponents(ItemStack stack, List<String> lines) {
        List<Material> materials = TinkerUtil.getMaterialsFromTagList(TagUtil.getBaseMaterialsTagList(stack));
        if (materials.isEmpty()) {
            lines.add(I18n.format("tooltip.tcongreedyaddon.arcane_components.empty"));
            return;
        }
        for (int index = 0; index < Math.min(materials.size(), requiredComponents.length); index++) {
            Material material = materials.get(index);
            ArcaneArmorPart part = (ArcaneArmorPart) requiredComponents[index].getPossibleParts().iterator().next();
            lines.add("");
            lines.add(material.getTextColor() + TextFormatting.UNDERLINE
                    + part.getItemstackWithMaterial(material).getDisplayName());
            lines.addAll(part.getMaterialStatsTooltip(material));
            lines.addAll(part.getTooltipTraitInfo(material));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public List<String> getInformation(ItemStack stack, boolean detailed) {
        TooltipBuilder tooltip = new TooltipBuilder(stack);
        tooltip.addDurability(!detailed);
        tooltip.add(formatArmor(magicArmor(stack)));
        tooltip.add(formatToughness(magicToughness(stack)));
        if (ToolHelper.getFreeModifiers(stack) > 0) {
            tooltip.addFreeModifiers();
        }
        if (detailed) {
            tooltip.addModifierInfo();
        }
        return tooltip.getTooltip();
    }

    @SideOnly(Side.CLIENT)
    static String formatArmor(float value) {
        return I18n.format("tooltip.tcongreedyaddon.magic_armor", String.format(Locale.ROOT, "%.2f", value));
    }

    @SideOnly(Side.CLIENT)
    static String formatToughness(float value) {
        return I18n.format("tooltip.tcongreedyaddon.magic_toughness", String.format(Locale.ROOT, "%.2f", value));
    }
}
