package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.traits.something.CombatTraitNetwork;
import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import com.smd.tcongreedyaddon.traits.something.TraitThermalCoating;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class CombatTraitClient {
    private static final List<Arc> ARCS = new ArrayList<>();
    private final KeyBinding reassemblyKey = new KeyBinding(
            "key.tcongreedyaddon.reassembly", Keyboard.KEY_V, "key.categories.tcongreedyaddon");

    public CombatTraitClient() {
        ClientRegistry.registerKeyBinding(reassemblyKey);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (reassemblyKey.isPressed() && mc.currentScreen == null && mc.player != null
                && !ReassemblyGroups.heldTool(mc.player).isEmpty()) {
            mc.displayGuiScreen(new ReassemblyScreen());
            CombatTraitNetwork.request(0, null);
        }
    }

    public static void receivePool(long ticket, List<String> ids) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof ReassemblyScreen) {
                ((ReassemblyScreen) mc.currentScreen).setPool(ticket, ids);
            }
        });
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().hasTagCompound()) {
            return;
        }
        for (ITrait trait : ReassemblyGroups.temporaryTraits(event.getItemStack(),
                TagUtil.getTraitsTagList(event.getItemStack().getTagCompound()))) {
            event.getToolTip().add(TextFormatting.AQUA.toString() + TextFormatting.ITALIC + trait.getLocalizedName());
        }
    }

    public static void receiveArc(int dimension, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.world != null && mc.world.provider.getDimension() == dimension) {
                ARCS.add(new Arc(mc.world, x, y, z));
            }
        });
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.isGamePaused()) {
            return;
        }
        for (Iterator<Arc> it = ARCS.iterator(); it.hasNext();) {
            Arc arc = it.next();
            if (arc.world != mc.world || ++arc.age >= TraitThermalCoating.DURATION) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void renderArcs(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (ARCS.isEmpty() || mc.world == null) {
            return;
        }

        RenderManager camera = mc.getRenderManager();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        // Scope direct GL state changes so Minecraft's cached state remains valid.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (Arc arc : ARCS) {
                if (arc.world == mc.world) {
                    arc.draw(buffer, camera, event.getPartialTicks());
                }
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static final class Arc {
        private static final int SEGMENTS = 48;
        private final World world;
        private final double x;
        private final double y;
        private final double z;
        private int age;

        private Arc(World world, double x, double y, double z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        private void draw(BufferBuilder buffer, RenderManager camera, float partialTicks) {
            float progress = (age + partialTicks) / TraitThermalCoating.DURATION;
            if (progress <= 0.0F || progress >= 1.0F) {
                return;
            }
            double radius = progress * TraitThermalCoating.RADIUS;
            double size = Math.min(radius * 2.0, 1.0);
            double fade = 1.0 - progress;
            int alpha = (int) (255 * Math.min(1.0, fade * 2.0));
            double cx = x - camera.viewerPosX;
            double cy = y - camera.viewerPosY;
            double cz = z - camera.viewerPosZ;
            double time = (age + partialTicks) * 2.0;

            for (int i = 0; i < SEGMENTS; i++) {
                double first = 2 * Math.PI * i / SEGMENTS;
                double second = 2 * Math.PI * ((i + 1) % SEGMENTS) / SEGMENTS;
                double firstRadius = radius - size * (0.09 + 0.08 * Math.sin(first * 19 + time));
                double secondRadius = radius - size * (0.09 + 0.08 * Math.sin(second * 19 + time));
                double firstY = cy + size * 0.085 * Math.sin(first * 17 - time);
                double secondY = cy + size * 0.085 * Math.sin(second * 17 - time);
                double firstX = cx + firstRadius * Math.cos(first);
                double firstZ = cz + firstRadius * Math.sin(first);
                double secondX = cx + secondRadius * Math.cos(second);
                double secondZ = cz + secondRadius * Math.sin(second);

                double glow = 0.14 * size;
                double core = 0.025 * size;
                // Crossed strips keep both the glow and the core visible from above and from the side.
                ribbon(buffer, firstX, firstY, firstZ, secondX, secondY, secondZ,
                        0, glow, 0, 0, glow, 0, 32, 104, 255, alpha / 3);
                ribbon(buffer, firstX, firstY, firstZ, secondX, secondY, secondZ,
                        glow * Math.cos(first), 0, glow * Math.sin(first),
                        glow * Math.cos(second), 0, glow * Math.sin(second), 32, 104, 255, alpha / 3);
                ribbon(buffer, firstX, firstY, firstZ, secondX, secondY, secondZ,
                        0, core, 0, 0, core, 0, 140, 214, 255, alpha);
                ribbon(buffer, firstX, firstY, firstZ, secondX, secondY, secondZ,
                        core * Math.cos(first), 0, core * Math.sin(first),
                        core * Math.cos(second), 0, core * Math.sin(second), 140, 214, 255, alpha);
            }
        }

        private static void ribbon(BufferBuilder buffer, double ax, double ay, double az,
                                   double bx, double by, double bz, double adx, double ady, double adz,
                                   double bdx, double bdy, double bdz, int red, int green, int blue, int alpha) {
            buffer.pos(ax - adx, ay - ady, az - adz).color(red, green, blue, 0).endVertex();
            buffer.pos(bx - bdx, by - bdy, bz - bdz).color(red, green, blue, 0).endVertex();
            buffer.pos(bx, by, bz).color(red, green, blue, alpha).endVertex();
            buffer.pos(ax, ay, az).color(red, green, blue, alpha).endVertex();
            buffer.pos(ax, ay, az).color(red, green, blue, alpha).endVertex();
            buffer.pos(bx, by, bz).color(red, green, blue, alpha).endVertex();
            buffer.pos(bx + bdx, by + bdy, bz + bdz).color(red, green, blue, 0).endVertex();
            buffer.pos(ax + adx, ay + ady, az + adz).color(red, green, blue, 0).endVertex();
        }
    }
}
