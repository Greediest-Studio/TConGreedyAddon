package com.smd.tcongreedyaddon.mixin.tt2;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.integration.tt2.StaffTemplateLimit;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.modifiers.TinkerGuiException;
import slimeknights.tconstruct.library.tinkering.TinkersItem;
import slimeknights.tconstruct.library.utils.ToolBuilder;

@Pseudo
@Mixin(targets = "xy177.tt2.tools.CraftsmanStaff", remap = false)
abstract class MixinCraftsmanStaff {
    @Inject(method = {"onUpdate", "func_77663_a"}, at = @At("HEAD"), require = 1)
    private void tcongreedyaddon$migrateStaff(ItemStack stack, World world, Entity entity, int slot,
                                               boolean selected, CallbackInfo ci) {
        if (world.isRemote) {
            return;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (StaffTemplateLimit.needsMigration(root) && StaffTemplateLimit.normalize(root)) {
            try {
                ToolBuilder.rebuildTool(root, (TinkersItem) stack.getItem());
            } catch (TinkerGuiException e) {
                TConGreedyAddon.LOGGER.warn("Could not recalculate all stats on a migrated craftsman staff", e);
            }
        }
    }
}
