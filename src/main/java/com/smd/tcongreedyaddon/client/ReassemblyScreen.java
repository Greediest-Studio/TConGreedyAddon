package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.traits.something.CombatTraitNetwork;
import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.config.GuiUtils;
import slimeknights.mantle.client.gui.book.GuiBook;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.book.content.ContentMaterial;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.traits.ITrait;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ReassemblyScreen extends GuiScreen {
    static final String KEY = "gui.tcongreedyaddon.reassembly.";
    private static final int REFRESH = 10;
    private static final int UNDO = 11;
    private static final int CONFIRM = 12;

    private long ticket;
    private boolean waiting = true;
    private List<String> pool = Collections.emptyList();
    private final Map<String, Material> tooltipMaterials = new HashMap<>();
    private final List<Integer> order = new ArrayList<>();
    private int left;
    private int top;
    private int columnWidth;

    void setPool(long ticket, List<String> choices) {
        waiting = false;
        if (this.ticket != ticket) {
            this.ticket = ticket;
            pool = choices;
            order.clear();
            tooltipMaterials.clear();
            if (!pool.isEmpty()) {
                for (Material material : TinkerRegistry.getAllMaterials()) {
                    for (ITrait trait : material.getAllTraits()) {
                        String id = trait.getIdentifier();
                        if (pool.contains(id)) {
                            tooltipMaterials.putIfAbsent(id, material);
                        }
                    }
                }
            }
        }
        initGui();
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int panelWidth = Math.min(344, width - 12);
        columnWidth = (panelWidth - 10) / 2;
        left = (width - panelWidth) / 2;
        top = (height - 216) / 2;
        addButton(new GuiButton(REFRESH, left + panelWidth - 64, top, 64, 20, I18n.format(KEY + "refresh")))
                .enabled = ticket != 0 && !waiting;
        for (int i = 0; i < pool.size(); i++) {
            GuiButton button = addButton(new TraitButton(i, left + i % 2 * (columnWidth + 10),
                    top + 25 + i / 2 * 20, columnWidth, name(i)));
            button.enabled = !waiting && !order.contains(i);
        }
        addButton(new GuiButton(UNDO, left, top + 195, 72, 20, I18n.format(KEY + "undo")))
                .enabled = !waiting && !order.isEmpty();
        addButton(new GuiButton(CONFIRM, left + panelWidth - 88, top + 195, 88, 20,
                I18n.format(KEY + "confirm"))).enabled = !waiting && order.size() == ReassemblyGroups.DRAW_SIZE;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case REFRESH:
                waiting = true;
                initGui();
                CombatTraitNetwork.request(ticket, null);
                break;
            case UNDO:
                order.remove(order.size() - 1);
                initGui();
                break;
            case CONFIRM:
                CombatTraitNetwork.request(ticket, order.stream().mapToInt(Integer::intValue).toArray());
                mc.displayGuiScreen(null);
                break;
            default:
                order.add(button.id);
                initGui();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        fontRenderer.drawStringWithShadow(I18n.format(KEY + "title"), left, top + 6, 0xF3CF84);
        if (pool.isEmpty()) {
            drawCenteredString(fontRenderer, I18n.format(KEY + (ticket == 0 ? "loading" : "empty")),
                    width / 2, top + 58, 0xDDDDDD);
        } else {
            for (int group = 0; group < ReassemblyGroups.GROUP_COUNT; group++) {
                int y = top + 129 + group * 12;
                int first = group * 2;
                fontRenderer.drawStringWithShadow(Integer.toString(group + 1), left, y, 0xF3CF84);
                for (int slot = 0; slot < 2; slot++) {
                    int index = first + slot;
                    String text = index < order.size() ? name(order.get(index)) : "-";
                    fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(text, columnWidth - 18),
                            left + 16 + slot * columnWidth, y, 0xDDDDDD);
                }
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (GuiButton button : buttonList) {
            if (button.id < pool.size() && button.isMouseOver()) {
                drawTraitTooltip(button.id, mouseX, mouseY);
                break;
            }
        }
    }

    private String name(int index) {
        String id = pool.get(index);
        ITrait trait = TinkerRegistry.getTrait(id);
        return trait == null ? id : trait.getLocalizedName();
    }

    private void drawTraitTooltip(int index, int mouseX, int mouseY) {
        String id = pool.get(index);
        ITrait trait = TinkerRegistry.getTrait(id);
        if (trait == null) {
            return;
        }

        Material material = tooltipMaterials.getOrDefault(id, Material.UNKNOWN);
        String[] tooltip = ContentMaterial.getTraitLines(Collections.singletonList(trait), material).get(0).tooltip;
        GuiUtils.drawHoveringText(Arrays.asList(tooltip), mouseX, mouseY, width, height, GuiBook.PAGE_WIDTH, fontRenderer);
        RenderHelper.disableStandardItemLighting();
    }

    private static final class TraitButton extends GuiButton {
        private TraitButton(int id, int x, int y, int width, String name) {
            super(id, x, y, width, 19, name);
        }

        @Override
        public void drawCenteredString(FontRenderer font, String text, int x, int y, int color) {
            int textWidth = font.getStringWidth(text);
            int availableWidth = Math.max(1, width - 8);
            if (textWidth <= availableWidth) {
                super.drawCenteredString(font, text, x, y, color);
                return;
            }

            float scale = (float) availableWidth / textWidth;
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate((float) x, y + 4.0F, 0.0F);
                GlStateManager.scale(scale, scale, 1.0F);
                font.drawStringWithShadow(text, -textWidth / 2.0F, -4.0F, color);
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
