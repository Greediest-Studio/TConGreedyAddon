package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.Tags;
import com.smd.tcongreedyaddon.util.MagicArmor;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import tfar.classicbar.ModUtils;
import tfar.classicbar.config.ModConfig;
import tfar.classicbar.overlays.IBarOverlay;

import java.util.List;
import java.util.Map;

public final class MagicArmorBar implements IBarOverlay {
    private static final ResourceLocation ICONS = new ResourceLocation(Tags.MOD_ID, "textures/gui/magic_armor.png");
    private static final int BAR_WIDTH = 81;
    private static final int ICON_SIZE = 9;
    private static final double POINTS_PER_LAYER = 20;

    private final IAttribute attribute;
    private final String name;
    private final int color;
    private final int highlight;
    private final boolean toughness;
    private boolean right;

    private MagicArmorBar(boolean toughness, String name, IAttribute attribute, int color, int highlight) {
        this.toughness = toughness;
        this.name = name;
        this.attribute = attribute;
        this.color = color;
        this.highlight = highlight;
        this.right = toughness;
    }

    public static void addToLayout(List<IBarOverlay> bars, Map<String, Object> offsets) {
        addAbove(bars, offsets, "armor", "health",
                new MagicArmorBar(false, "magicarmor", MagicArmor.ARMOR, 0xBE97EB, 0xE2C8FF));
        addAbove(bars, offsets, "armortoughness", "food",
                new MagicArmorBar(true, "magicarmortoughness", MagicArmor.TOUGHNESS, 0x723BA8, 0xA665DD));
    }

    private static void addAbove(List<IBarOverlay> bars, Map<String, Object> offsets, String counterpart,
            String fallback, MagicArmorBar overlay) {
        int index = indexOf(bars, counterpart);
        Object offset = offsets == null ? null : offsets.get(counterpart);
        if (offset != null) {
            offsets.putIfAbsent(overlay.name(), offset);
        }
        if (index < 0) {
            index = indexOf(bars, fallback);
        }
        if (index < 0) {
            bars.add(overlay);
        } else {
            bars.add(index + 1, overlay.setSide(bars.get(index).rightHandSide()));
        }
    }

    private static int indexOf(List<IBarOverlay> bars, String name) {
        for (int index = 0; index < bars.size(); index++) {
            if (name.equals(bars.get(index).name())) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public boolean shouldRender(EntityPlayer player) {
        return value(player) > 0;
    }

    @Override
    public boolean rightHandSide() {
        return right;
    }

    @Override
    public IBarOverlay setSide(boolean right) {
        this.right = right;
        return this;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public void renderBar(EntityPlayer player, int width, int height) {
        int x = xStart(width);
        int y = height - getSidedOffset();
        double value = value(player);
        ModUtils.mc.getTextureManager().bindTexture(ModUtils.ICON_BAR);
        GlStateManager.enableBlend();
        try {
            GlStateManager.color(1, 1, 1, 1);
            if (value < POINTS_PER_LAYER) {
                int fill = ModUtils.getWidth(value, POINTS_PER_LAYER);
                int frameX = right ? x + BAR_WIDTH - fill - 3 : x;
                ModUtils.drawScaledBar(value, POINTS_PER_LAYER, frameX, y, !right);
                drawFill(frameX + 1, y, fill, color);
                return;
            }

            ModUtils.drawTexturedModalRect(x, y, 0, 0, BAR_WIDTH, 9);
            drawFill(x + 1, y, BAR_WIDTH - 2, color);
            if (value > POINTS_PER_LAYER) {
                double extra = Math.min((value - POINTS_PER_LAYER) / POINTS_PER_LAYER, 1);
                int fill = (int) Math.ceil(extra * (BAR_WIDTH - 2));
                int start = right ? x + BAR_WIDTH - 1 - fill : x + 1;
                drawFill(start, y, fill, highlight);
            }
        } finally {
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.disableBlend();
        }
    }

    private void drawFill(int x, int y, int fill, int rgb) {
        GlStateManager.color((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
        ModUtils.drawTexturedModalRect(x, y + 1, 1, 10, fill, 7);
    }

    @Override
    public boolean shouldRenderText() {
        return true;
    }

    @Override
    public void renderText(EntityPlayer player, int width, int height) {
        String text = Integer.toString((int) Math.floor(value(player)));
        int spacing = ModConfig.general.displayIcons ? ICON_SIZE + 1 : 0;
        int x = right ? xStart(width) + BAR_WIDTH + spacing + 1
                : xStart(width) - ModUtils.getStringLength(text) - spacing - 4;
        ModUtils.drawStringOnHUD(text, x, height - getSidedOffset() - 1, highlight);
    }

    @Override
    public void renderIcon(EntityPlayer player, int width, int height) {
        int x = xStart(width) + (right ? BAR_WIDTH + 1 : -ICON_SIZE - 1);
        int y = height - getSidedOffset();
        ModUtils.mc.getTextureManager().bindTexture(ICONS);
        GlStateManager.color(1, 1, 1, 1);
        Gui.drawModalRectWithCustomSizedTexture(x, y, toughness ? ICON_SIZE : 0, 0,
                ICON_SIZE, ICON_SIZE, 32, 16);
        ModUtils.mc.getTextureManager().bindTexture(ModUtils.ICON_BAR);
    }

    private int xStart(int width) {
        return width / 2 + (right ? 10 : -91);
    }

    private double value(EntityPlayer player) {
        IAttributeInstance instance = player.getEntityAttribute(attribute);
        return instance == null ? 0 : instance.getAttributeValue();
    }
}
