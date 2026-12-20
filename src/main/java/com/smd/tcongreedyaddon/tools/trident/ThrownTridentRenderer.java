package com.smd.tcongreedyaddon.tools.trident;

import com.smd.tcongreedyaddon.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;
import slimeknights.tconstruct.library.TinkerRegistry;

final class ThrownTridentRenderer extends Render<ThrownTrident> {
    static final ResourceLocation TEXTURE =
            new ResourceLocation(Tags.MOD_ID, "textures/entity/thrown_trident.png");
    static final ResourceLocation CHROMASTEEL_TEXTURE =
            new ResourceLocation(Tags.MOD_ID, "entity/thrown_trident_chromasteel");
    private static final String CHROMASTEEL_SPRITE = CHROMASTEEL_TEXTURE.toString();
    private final TridentModel model = new TridentModel();

    ThrownTridentRenderer(RenderManager manager) {
        super(manager);
    }

    @Override
    public boolean shouldRender(ThrownTrident entity, ICamera camera, double x, double y, double z) {
        return entity.isInRangeToRender3d(x, y, z)
                && (entity.ignoreFrustumCheck || camera.isBoundingBoxInFrustum(entity.getEntityBoundingBox().grow(1.75D)));
    }

    @Override
    public void doRender(ThrownTrident entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.weapon().isEmpty()) {
            return;
        }
        bindEntityTexture(entity);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, z);
            float yaw = entity.prevRotationYaw
                    + MathHelper.wrapDegrees(entity.rotationYaw - entity.prevRotationYaw) * partialTicks;
            float pitch = entity.prevRotationPitch
                    + MathHelper.wrapDegrees(entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
            GlStateManager.rotate(yaw - 90F, 0F, 1F, 0F);
            GlStateManager.rotate(pitch + 90F, 0F, 0F, 1F);
            model.render(entity);
        } finally {
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.popMatrix();
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(ThrownTrident entity) {
        return TEXTURE;
    }

    static final class TridentModel extends ModelBase {
        private static final float MODEL_SCALE = 1F / 16F;
        private final ModelRenderer[] parts = new ModelRenderer[5];

        TridentModel() {
            textureWidth = 32;
            textureHeight = 32;
            parts[TinkerTrident.CENTER_BLADE] = box(0, 0, -0.5F, -4F, 1, 4, false);
            parts[TinkerTrident.LEFT_BLADE] = box(4, 3, -2.5F, -3F, 1, 4, false);
            parts[TinkerTrident.RIGHT_BLADE] = box(4, 3, 1.5F, -3F, 1, 4, true);
            parts[TinkerTrident.ASSEMBLY_CORE] = box(4, 0, -1.5F, 0F, 3, 2, false);
            parts[TinkerTrident.HANDLE] = box(0, 6, -0.5F, 2F, 1, 25, false);
        }

        private ModelRenderer box(int u, int v, float x, float y, int width, int height, boolean mirror) {
            ModelRenderer part = new ModelRenderer(this, u, v);
            part.mirror = mirror;
            part.addBox(x, y, -0.5F, width, height, 1);
            return part;
        }

        void render(NBTTagList materials) {
            int chromasteelParts = ThrownTrident.chromasteelParts(materials);
            TextureAtlasSprite chromasteel = getChromasteelSprite(chromasteelParts);
            for (int index = 0; index < parts.length; index++) {
                if (chromasteel == null || (chromasteelParts & (1 << index)) == 0) {
                    renderPart(index, TinkerRegistry.getMaterial(materials.getStringTagAt(index)).materialTextColor);
                }
            }
            if (chromasteel != null) {
                renderChromasteel(chromasteel, chromasteelParts);
            }
        }

        void render(ThrownTrident entity) {
            int chromasteelParts = entity.getChromasteelParts();
            TextureAtlasSprite chromasteel = getChromasteelSprite(chromasteelParts);
            for (int index = 0; index < parts.length; index++) {
                if (chromasteel == null || (chromasteelParts & (1 << index)) == 0) {
                    renderPart(index, entity.getMaterialColor(index));
                }
            }
            if (chromasteel != null) {
                renderChromasteel(chromasteel, chromasteelParts);
            }
        }

        private static TextureAtlasSprite getChromasteelSprite(int chromasteelParts) {
            if (chromasteelParts == 0) {
                return null;
            }
            TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
            TextureAtlasSprite sprite = atlas.getAtlasSprite(CHROMASTEEL_SPRITE);
            return sprite == atlas.getMissingSprite() ? null : sprite;
        }

        private void renderChromasteel(TextureAtlasSprite sprite, int chromasteelParts) {
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            // Map the model's existing UVs onto the animated sprite.
            GlStateManager.matrixMode(GL11.GL_TEXTURE);
            GlStateManager.pushMatrix();
            GlStateManager.translate(sprite.getMinU(), sprite.getMinV(), 0F);
            GlStateManager.scale(sprite.getMaxU() - sprite.getMinU(), sprite.getMaxV() - sprite.getMinV(), 1F);
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            try {
                for (int index = 0; index < parts.length; index++) {
                    if ((chromasteelParts & (1 << index)) != 0) {
                        renderPart(index, 0xffffff);
                    }
                }
            } finally {
                GlStateManager.matrixMode(GL11.GL_TEXTURE);
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(GL11.GL_MODELVIEW);
                mc.getTextureManager().bindTexture(TEXTURE);
            }
        }

        private void renderPart(int index, int color) {
            GlStateManager.color((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F,
                    (color & 255) / 255F, 1F);
            parts[index].render(MODEL_SCALE);
        }
    }
}
