package com.smd.tcongreedyaddon.tools.trident;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.modifiers.IToolMod;
import slimeknights.tconstruct.library.modifiers.ModifierAspect;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.modifiers.ModifierTrait;
import slimeknights.tconstruct.library.utils.TinkerUtil;

public final class TridentModifier extends ModifierTrait {
    static final String RIPTIDE = "trident_riptide";
    static final String CHANNELING = "trident_channeling";
    static final String LOYALTY = "trident_loyalty";
    private static final int[] RIPTIDE_TOTALS = {1, 3, 7};
    private static final int[] CHANNELING_TOTALS = {5};
    private static final int[] LOYALTY_TOTALS = {4, 12, 28, 60, 124};

    private TridentModifier(String id, int color, int... totals) {
        super(id, color, totals.length, 1);
        aspects.clear();
        addAspects(new ModifierAspect.MultiAspect(this, color, totals.length, 1, 1) {
            @Override
            protected int getMaxForLevel(int level) {
                return level <= 0 ? 0 : totals[Math.min(level, totals.length) - 1];
            }
        });
    }

    public static void registerAll() {
        registerIngredient(RIPTIDE, 0x63CBE3, "heart_of_the_sea", RIPTIDE_TOTALS);
        registerIngredient(CHANNELING, 0xE3BE73, "lightning_rod", CHANNELING_TOTALS);
        new TridentModifier(LOYALTY, 0xF3D46F, LOYALTY_TOTALS)
                .addRecipeMatch(RecipeMatch.of(Items.GOLD_INGOT));
    }

    private static void registerIngredient(String id, int color, String ingredient, int... totals) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("farmers_future_delight", ingredient));
        TridentModifier modifier = new TridentModifier(id, color, totals);
        if (item != null && item != Items.AIR) {
            modifier.addRecipeMatch(RecipeMatch.of(item));
        }
    }

    @Override
    public boolean canApplyCustom(ItemStack stack) {
        return stack.getItem() instanceof TinkerTrident && super.canApplyCustom(stack);
    }

    @Override
    public boolean canApplyTogether(IToolMod other) {
        if (other instanceof TridentModifier && other != this) {
            return !RIPTIDE.equals(identifier) && !RIPTIDE.equals(((TridentModifier) other).identifier);
        }
        return super.canApplyTogether(other);
    }

    @Override
    public String getTooltip(NBTTagCompound tag, boolean detailed) {
        ModifierNBT.IntegerNBT data = ModifierNBT.readInteger(tag);
        int level = power(data.current, identifier);
        if (LOYALTY.equals(identifier) && level == LOYALTY_TOTALS.length) {
            return I18n.translateToLocal("modifier.trident_loyalty.recall");
        }
        if (CHANNELING.equals(identifier)) {
            return getLocalizedName() + " (" + level * 20 + "%)";
        }
        return getLeveledTooltip(level, detailed && data.current < data.max
                ? " (" + data.current + "/" + data.max + ")" : "");
    }

    static int power(ItemStack stack, String modifier) {
        int count = ModifierNBT.readInteger(TinkerUtil.getModifierTag(stack, modifier)).current;
        return power(count, modifier);
    }

    private static int power(int count, String modifier) {
        if (CHANNELING.equals(modifier)) {
            return Math.min(CHANNELING_TOTALS[0], Math.max(0, count));
        }
        int[] totals = RIPTIDE.equals(modifier) ? RIPTIDE_TOTALS : LOYALTY_TOTALS;
        int level = 0;
        while (level < totals.length && count >= totals[level]) {
            level++;
        }
        return level;
    }
}
