package com.smd.tcongreedyaddon.tools.trident;

import com.smd.tcongreedyaddon.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.tconstruct.library.events.ProjectileEvent;
import slimeknights.tconstruct.library.materials.*;
import slimeknights.tconstruct.library.tinkering.Category;
import slimeknights.tconstruct.library.tinkering.PartMaterialType;
import slimeknights.tconstruct.library.tools.SwordCore;
import slimeknights.tconstruct.library.tools.ToolNBT;
import slimeknights.tconstruct.library.tools.ToolPart;
import slimeknights.tconstruct.library.traits.IProjectileTrait;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public final class TinkerTrident extends SwordCore {
    static final int CENTER_BLADE = 0;
    static final int LEFT_BLADE = 1;
    static final int RIGHT_BLADE = 2;
    static final int ASSEMBLY_CORE = 3;
    static final int HANDLE = 4;

    public TinkerTrident(ToolPart tip, ToolPart core) {
        super(PartMaterialType.head(tip), PartMaterialType.head(TinkerTools.swordBlade),
                PartMaterialType.head(TinkerTools.swordBlade), PartMaterialType.extra(core),
                PartMaterialType.handle(TinkerTools.toughToolRod));
        addCategory(Category.WEAPON);
        setRegistryName(Tags.MOD_ID, "trident").setTranslationKey("tcongreedyaddon.trident");
        addPropertyOverride(new ResourceLocation("throwing"), (stack, world, entity) ->
                entity != null && entity.isHandActive() && entity.getActiveItemStack() == stack ? 1F : 0F);
    }

    @Override
    protected ToolNBT buildTagData(List<Material> materials) {
        HeadMaterialStats tip = materials.get(CENTER_BLADE).getStatsOrUnknown(MaterialTypes.HEAD);
        HeadMaterialStats left = materials.get(LEFT_BLADE).getStatsOrUnknown(MaterialTypes.HEAD);
        HeadMaterialStats right = materials.get(RIGHT_BLADE).getStatsOrUnknown(MaterialTypes.HEAD);
        ExtraMaterialStats core = materials.get(ASSEMBLY_CORE).getStatsOrUnknown(MaterialTypes.EXTRA);
        HandleMaterialStats handle = materials.get(HANDLE).getStatsOrUnknown(MaterialTypes.HANDLE);
        ToolNBT data = new ToolNBT().head(tip, left, right);
        data.durability = Math.max(1, Math.round((tip.durability + (left.durability + (float) right.durability)
                / 2F + core.extraDurability) * handle.modifier + handle.durability));
        data.attack = 0.6F * tip.attack + 0.2F * (left.attack + right.attack);
        return data;
    }

    @Override public float damagePotential() { return 1.1F; }
    @Override public double attackSpeed() { return 1.1D; }
    @Override public int[] getRepairParts() { return new int[] {0, 1, 2}; }
    @Override public int getMaxItemUseDuration(ItemStack stack) { return 72000; }
    @Override public EnumAction getItemUseAction(ItemStack stack) { return EnumAction.BOW; }

    public float rangedDamage(ItemStack stack) {
        return ToolHelper.getActualAttack(stack) * (8F / 9F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getLocalizedDescription() {
        String key = getTranslationKey() + ".desc";
        if (I18n.hasKey(key)) {
            String description = I18n.format(key);
            if (!description.isEmpty() && !key.equals(description)) {
                return description;
            }
        }

        String language = Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode();
        return "zh_cn".equals(language)
                ? "可近战刺击，也可按住右键蓄力后松开投掷。投掷伤害为面板攻击力的 8/9。"
                : "Stab in melee or hold right-click to charge and release to throw. Throws deal 8/9 of the listed attack damage.";
    }

    ItemStack projectileStack(ItemStack weapon) {
        ItemStack projectile = weapon.copy();
        List<Material> materials = TinkerUtil.getMaterialsFromTagList(TagUtil.getBaseMaterialsTagList(weapon));
        if (materials.size() != getRequiredComponents().size()) {
            return projectile;
        }
        Set<String> tipTraits = new HashSet<>();
        Set<String> otherTraits = new HashSet<>();
        for (int index = 0; index < materials.size(); index++) {
            Set<String> traits = index == CENTER_BLADE ? tipTraits : otherTraits;
            for (ITrait trait : getRequiredComponents().get(index).getApplicableTraitsForMaterial(materials.get(index))) {
                traits.add(trait.getIdentifier());
            }
        }
        NBTTagList traits = new NBTTagList();
        for (ITrait trait : TinkerUtil.getTraitsOrdered(weapon)) {
            String id = trait.getIdentifier();
            if (!(trait instanceof IProjectileTrait) || tipTraits.contains(id)
                    || !otherTraits.contains(id) || TinkerUtil.hasModifier(TagUtil.getTagSafe(weapon), id)) {
                traits.appendTag(new NBTTagString(id));
            }
        }
        TagUtil.setTraitsTagList(projectile, traits);
        return projectile;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public List<String> getInformation(ItemStack stack, boolean detailed) {
        List<String> lines = new ArrayList<>(super.getInformation(stack, detailed));
        lines.set(1, HeadMaterialStats.formatAttack(ToolHelper.getActualAttack(stack)));
        lines.add(2, HeadMaterialStats.formatNumber("tooltip.tcongreedyaddon.trident_throw_damage",
                HeadMaterialStats.COLOR_Attack, rangedDamage(stack)));
        return lines;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (ToolHelper.isBroken(stack) || (TridentModifier.power(stack, TridentModifier.RIPTIDE) > 0
                && (!player.isWet() || player.isRiding()))) {
            return ActionResult.newResult(EnumActionResult.FAIL, stack);
        }
        player.setActiveHand(hand);
        return ActionResult.newResult(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {
        if (!(entity instanceof EntityPlayer) || ToolHelper.isBroken(stack)
                || getMaxItemUseDuration(stack) - timeLeft < 10) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        EnumHand hand = player.getActiveHand();
        int riptide = TridentModifier.power(stack, TridentModifier.RIPTIDE);
        if (riptide > 0) {
            if (!player.isWet() || player.isRiding()) {
                return;
            }
            if (!world.isRemote) {
                ToolHelper.damageTool(stack, 1, player);
                play(world, player, "riptide_" + riptide);
                TridentRiptide.start(player, hand, stack, riptide);
            }
            return;
        }
        if (!world.isRemote) {
            ItemStack thrown = stack.copy();
            if (!player.capabilities.isCreativeMode) {
                ToolHelper.damageTool(thrown, 1, player);
            }
            ThrownTrident projectile = new ThrownTrident(world, player, thrown, hand);
            projectile.shoot(player, player.rotationPitch, player.rotationYaw, 0, 2.5F, 1F);
            projectile.pickupStatus = player.capabilities.isCreativeMode
                    ? EntityArrow.PickupStatus.CREATIVE_ONLY : EntityArrow.PickupStatus.ALLOWED;
            if (ProjectileEvent.OnLaunch.fireEvent(projectile, stack, player) && world.spawnEntity(projectile)) {
                if (!player.capabilities.isCreativeMode) {
                    stack.shrink(1);
                }
                play(world, player, "throw");
            }
        }
    }

    static SoundEvent sound(String id) {
        SoundEvent event = SoundEvent.REGISTRY.getObject(new ResourceLocation("farmers_future_delight", "item.trident." + id));
        return event == null ? SoundEvents.ENTITY_ARROW_SHOOT : event;
    }

    private static void play(World world, EntityPlayer player, String id) {
        world.playSound(null, player.posX, player.posY, player.posZ, sound(id), SoundCategory.PLAYERS, 1, 1);
    }
}
