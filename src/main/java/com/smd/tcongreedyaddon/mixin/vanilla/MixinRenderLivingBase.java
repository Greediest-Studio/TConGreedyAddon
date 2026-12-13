package com.smd.tcongreedyaddon.mixin.vanilla;

import com.smd.tcongreedyaddon.client.MistveilVisibility;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderLivingBase.class)
public abstract class MixinRenderLivingBase {

    @Redirect(
            method = "renderModel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/EntityLivingBase;isInvisibleToPlayer(Lnet/minecraft/entity/player/EntityPlayer;)Z"
            )
    )
    private boolean tcongreedyaddon$revealInvisibleEntity(EntityLivingBase entity, EntityPlayer viewer) {
        return !MistveilVisibility.canSeeInvisibleEntities(viewer) && entity.isInvisibleToPlayer(viewer);
    }
}
