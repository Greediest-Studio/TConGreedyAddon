package com.smd.tcongreedyaddon.traits.conarm;

import c4.conarm.lib.traits.AbstractArmorTrait;
import com.smd.tcongreedyaddon.Tags;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.utils.TinkerUtil;

public final class TraitThermalDefense extends AbstractArmorTrait {
    private static final int BUFF_DURATION = 400;
    private static final int RETALIATION_DURATION = 1400;
    private static final int ARMOR_BREAK_DURATION = 200;
    private static final ResourceLocation SHOCKED = new ResourceLocation("cofhcore", "shocked");
    private static final ResourceLocation PARALYSED = new ResourceLocation("tiths", "paralysed");
    private static final ResourceLocation COFH_ENDERFERENCE = new ResourceLocation("cofhcore", "enderference");
    private static final ResourceLocation TINKER_ENDERFERENCE = new ResourceLocation("tconstruct", "enderference");
    private static final ResourceLocation LIGHTNING_RESISTANCE = new ResourceLocation("cofhcore", "lightning_resistance");
    private static final ResourceLocation COLD_RESISTANCE = new ResourceLocation("cofhcore", "cold_resistance");
    public static final Potion ARMOR_BREAK = new ArmorBreak();

    public TraitThermalDefense() {
        super("thermaldefense", 0xFFB884);
    }

    @Override
    public void onArmorTick(ItemStack armor, World world, EntityPlayer wearer) {
        if (world.isRemote) {
            return;
        }
        PotionEffect fireResistance = wearer.getActivePotionEffect(MobEffects.FIRE_RESISTANCE);
        if (fireResistance != null && fireResistance.getDuration() > BUFF_DURATION - 40 && wearer.ticksExisted % 40 != 0) {
            return;
        }
        int level = level(armor);
        apply(wearer, MobEffects.FIRE_RESISTANCE, BUFF_DURATION, level, false);
        apply(wearer, Potion.REGISTRY.getObject(LIGHTNING_RESISTANCE), BUFF_DURATION, level, false);
        apply(wearer, Potion.REGISTRY.getObject(COLD_RESISTANCE), BUFF_DURATION, level, false);
    }

    @Override
    public float onHurt(ItemStack armor, EntityPlayer wearer, DamageSource source, float damage, float currentDamage,
                        LivingHurtEvent event) {
        if (wearer.world.isRemote || event.isCanceled() || !(currentDamage > 0)) {
            return currentDamage;
        }

        int level = level(armor);
        apply(wearer, MobEffects.HASTE, BUFF_DURATION, Math.max(2, level * 2 - 1), false);
        apply(wearer, MobEffects.SPEED, BUFF_DURATION, 2, false);
        apply(wearer, MobEffects.RESISTANCE, BUFF_DURATION, 2, false);
        apply(wearer, MobEffects.STRENGTH, BUFF_DURATION, 2, false);

        if (wearer.getRNG().nextFloat() < 0.15F) {
            event.setCanceled(true);
            return 0;
        }
        if (source.getTrueSource() instanceof EntityLivingBase && !(source.getTrueSource() instanceof EntityPlayer)) {
            retaliate((EntityLivingBase) source.getTrueSource(), level);
        }
        if (source == DamageSource.LIGHTNING_BOLT && Potion.REGISTRY.getObject(LIGHTNING_RESISTANCE) == null) {
            currentDamage *= Math.max(0.0F, 1.0F - 0.2F * (level + 1));
        }
        return source.isMagicDamage() || source.isExplosion() ? currentDamage * 0.5F : currentDamage;
    }

    private static void retaliate(EntityLivingBase attacker, int level) {
        Potion shock = Potion.REGISTRY.getObject(SHOCKED);
        if (shock == null) {
            apply(attacker, Potion.REGISTRY.getObject(PARALYSED), 100, 0, true);
        } else {
            apply(attacker, shock, RETALIATION_DURATION, level * 2, true);
        }
        Potion enderference = Potion.REGISTRY.getObject(COFH_ENDERFERENCE);
        if (enderference == null) {
            enderference = Potion.REGISTRY.getObject(TINKER_ENDERFERENCE);
        }
        apply(attacker, enderference, RETALIATION_DURATION, level * 2, false);
        apply(attacker, MobEffects.SLOWNESS, RETALIATION_DURATION, level * 2, true);
        apply(attacker, MobEffects.GLOWING, RETALIATION_DURATION, 0, false);
        apply(attacker, ARMOR_BREAK, ARMOR_BREAK_DURATION, 0, false);
    }

    private int level(ItemStack armor) {
        return Math.max(1, ModifierNBT.readTag(TinkerUtil.getModifierTag(armor, getIdentifier())).level);
    }

    private static void apply(EntityLivingBase entity, Potion potion, int duration, int amplifier, boolean particles) {
        if (potion != null) {
            entity.addPotionEffect(new PotionEffect(potion, duration, amplifier, false, particles));
        }
    }

    private static final class ArmorBreak extends Potion {
        private ArmorBreak() {
            super(true, 0xFFB884);
            setRegistryName(Tags.MOD_ID, "thermal_armor_break");
            setPotionName("effect.tcongreedyaddon.thermal_armor_break");
            registerPotionAttributeModifier(SharedMonsterAttributes.ARMOR,
                    "3b22fcea-59ac-4d31-9a4b-326eb2c1df26", -0.5, 2);
        }
    }
}
