package com.smd.tcongreedyaddon.client.render.material;

import com.google.gson.JsonParseException;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import slimeknights.tconstruct.library.client.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.RenderUtil;
import slimeknights.tconstruct.library.client.material.deserializers.AbstractRenderInfoDeserializer;
import slimeknights.tconstruct.library.client.texture.AbstractColoredTexture;

import java.util.Arrays;

public class EdgeMulticolourMaterialRenderInfo extends MaterialRenderInfo.AbstractMaterialRenderInfo {

    private static final double ORIGIN_ANGLE = Math.PI / 4.0D;

    private final int[] inner;
    private final int[] outer;
    private final float bleed;

    public EdgeMulticolourMaterialRenderInfo(int[] inner, int[] outer, float bleed) {
        if (inner.length == 0 || outer.length == 0) {
            throw new IllegalArgumentException("Inner and outer colour arrays must not be empty");
        }
        this.inner = inner.clone();
        this.outer = outer.clone();
        for (int i = 0; i < this.outer.length; i++) {
            this.outer[i] |= 0xFF000000;
        }
        this.bleed = bleed;
    }

    @Override
    public TextureAtlasSprite getTexture(ResourceLocation baseTexture, String location) {
        return new EdgeMulticolourTexture(baseTexture, location);
    }

    private class EdgeMulticolourTexture extends AbstractColoredTexture {

        EdgeMulticolourTexture(ResourceLocation baseTextureLocation, String spriteName) {
            super(baseTextureLocation, spriteName);
        }

        @Override
        protected int colorPixel(int pixel, int pxCoord) {
            return pixel;
        }

        @Override
        protected void postProcess(int[] data) {
            int[] original = Arrays.copyOf(data, data.length);
            double centreX = width / 2.0D;
            double centreY = height / 2.0D;

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int index = y * width + x;
                    int sourceColour = original[index];
                    if (RenderUtil.alpha(sourceColour) <= 0) {
                        data[index] = 0x00000000;
                        continue;
                    }

                    double xOffset = x + 0.5D - centreX;
                    double yOffset = centreY - (y + 0.5D);
                    double angle = xOffset == 0.0D && yOffset == 0.0D
                            ? 0.0D
                            : Math.atan2(yOffset, xOffset) - ORIGIN_ANGLE;

                    if (isEdgePixel(original, x, y)) {
                        int gradientColour = CyclicColourGradient.sample(outer, angle);
                        data[index] = tintColour(gradientColour, sourceColour, bleed);
                    } else {
                        int gradientColour = CyclicColourGradient.sample(inner, angle);
                        data[index] = multiplyColours(gradientColour, sourceColour);
                    }
                }
            }
        }

        private boolean isEdgePixel(int[] original, int x, int y) {
            return x == 0 || y == 0 || x + 1 == width || y + 1 == height
                    || RenderUtil.alpha(original[y * width + x + 1]) <= 0
                    || RenderUtil.alpha(original[y * width + x - 1]) <= 0
                    || RenderUtil.alpha(original[(y + 1) * width + x]) <= 0
                    || RenderUtil.alpha(original[(y - 1) * width + x]) <= 0;
        }
    }

    private static int multiplyColours(int first, int second) {
        return RenderUtil.compose(
                RenderUtil.red(first) * RenderUtil.red(second) / 255,
                RenderUtil.green(first) * RenderUtil.green(second) / 255,
                RenderUtil.blue(first) * RenderUtil.blue(second) / 255,
                Math.max(RenderUtil.alpha(first), RenderUtil.alpha(second)));
    }

    private static int tintColour(int base, int tint, float strength) {
        return RenderUtil.compose(
                MathHelper.clamp(Math.round(RenderUtil.red(base) + (RenderUtil.red(tint) - 0x7F) * strength), 0, 0xFF),
                MathHelper.clamp(Math.round(RenderUtil.green(base) + (RenderUtil.green(tint) - 0x7F) * strength), 0, 0xFF),
                MathHelper.clamp(Math.round(RenderUtil.blue(base) + (RenderUtil.blue(tint) - 0x7F) * strength), 0, 0xFF),
                RenderUtil.alpha(base));
    }

    public static class Deserializer extends AbstractRenderInfoDeserializer {

        private String[] inner;
        private String[] outer;
        private float bleed;

        @Override
        public MaterialRenderInfo getMaterialRenderInfo() {
            return new EdgeMulticolourMaterialRenderInfo(
                    parseColours(inner, "inner"), parseColours(outer, "outer"), bleed);
        }

        private int[] parseColours(String[] values, String parameter) {
            if (values == null || values.length == 0) {
                throw new JsonParseException("edge_muticolour parameter '" + parameter + "' must be a non-empty array");
            }

            int[] colours = new int[values.length];
            for (int i = 0; i < values.length; i++) {
                try {
                    colours[i] = fromHex(values[i]);
                } catch (NumberFormatException | NullPointerException e) {
                    throw new JsonParseException("Invalid hexadecimal colour in edge_muticolour parameter '"
                            + parameter + "' at index " + i, e);
                }
            }
            return colours;
        }
    }
}
