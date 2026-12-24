package com.smd.tcongreedyaddon.plugin.abyssalcraft;

import javax.annotation.Nullable;

import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;

/** A view of one customer's offers. The remnant still owns stock, uses and restocking. */
public final class AssimilatedRemnantMerchant implements IMerchant {
    private final IMerchant remnant;

    public AssimilatedRemnantMerchant(IMerchant remnant) {
        this.remnant = remnant;
    }

    @Override
    public MerchantRecipeList getRecipes(EntityPlayer player) {
        MerchantRecipeList original = remnant.getRecipes(player);
        if (original == null) {
            return null;
        }
        MerchantRecipeList offers = new MerchantRecipeList();
        for (MerchantRecipe recipe : original) {
            offers.add(new DiscountedRecipe(recipe));
        }
        return offers;
    }

    @Override
    public void useRecipe(MerchantRecipe recipe) {
        remnant.useRecipe(recipe instanceof DiscountedRecipe ? ((DiscountedRecipe) recipe).original : recipe);
    }

    @Override
    public void setCustomer(@Nullable EntityPlayer player) {
        remnant.setCustomer(player);
    }

    @Override
    public EntityPlayer getCustomer() {
        return remnant.getCustomer();
    }

    @Override
    public void setRecipes(@Nullable MerchantRecipeList recipes) {
        remnant.setRecipes(recipes);
    }

    @Override
    public void verifySellingItem(ItemStack stack) {
        remnant.verifySellingItem(stack);
    }

    @Override
    public ITextComponent getDisplayName() {
        return remnant.getDisplayName();
    }

    @Override
    public World getWorld() {
        return remnant.getWorld();
    }

    @Override
    public BlockPos getPos() {
        return remnant.getPos();
    }

    private static final class DiscountedRecipe extends MerchantRecipe {
        private final MerchantRecipe original;

        private DiscountedRecipe(MerchantRecipe original) {
            super(original.getItemToBuy().copy(), original.getSecondItemToBuy().copy(),
                    doubledOutput(original.getItemToSell()), original.getToolUses(), original.getMaxTradeUses());
            this.original = original;
        }

        @Override
        public boolean getRewardsExp() {
            return original.getRewardsExp();
        }

        private static ItemStack doubledOutput(ItemStack stack) {
            ItemStack output = stack.copy();
            if (!output.isEmpty()) {
                output.setCount(Math.min(64, output.getCount() * 2));
            }
            return output;
        }
    }
}
