package com.smd.tcongreedyaddon.client;

import com.smd.tcongreedyaddon.traits.something.CombatTraitNetwork;
import com.smd.tcongreedyaddon.traits.something.TraitFrostFreeze;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.HashMap;
import java.util.Map;

public final class FrostFreezeClient {
    private static final Map<Integer, ArcFrame> ARCS = new HashMap<>();

    private final KeyBinding activeAttack = new KeyBinding(
            "key.tcongreedyaddon.active_attack", Keyboard.KEY_X, "key.categories.tcongreedyaddon");

    public FrostFreezeClient() {
        ClientRegistry.registerKeyBinding(activeAttack);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        while (activeAttack.isPressed()) {
            if (mc.currentScreen == null && mc.player != null
                    && TraitFrostFreeze.canCast(mc.player.getHeldItemMainhand())) {
                CombatTraitNetwork.requestFrostFreeze();
            }
        }
    }

    public static void receiveArc(int dimension, int caster, Vec3d start, Vec3d end, Vec3d forward) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.world != null && mc.world.provider.getDimension() == dimension) {
                ARCS.put(caster, new ArcFrame(start, end, forward));
            }
        });
    }

    public static void swingMainHand() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            EntityPlayerSP player = mc.player;
            if (player != null) {
                // Play the confirmed swing locally without sending another animation packet.
                player.swingingHand = EnumHand.MAIN_HAND;
                player.swingProgressInt = -1;
                player.isSwingInProgress = true;
            }
        });
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || mc.world == null || mc.isGamePaused()) {
            return;
        }
        ARCS.values().removeIf(frame -> ++frame.age > 2);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (world.isRemote) {
            ARCS.clear();
        }
    }

    @SubscribeEvent
    public void renderArcs(RenderWorldLastEvent event) {
        if (ARCS.isEmpty()) {
            return;
        }
        RenderManager camera = Minecraft.getMinecraft().getRenderManager();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        beginDraw();
        try {
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (ArcFrame frame : ARCS.values()) {
                frame.draw(buffer, camera, event.getPartialTicks());
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void beginDraw() {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static void vertex(BufferBuilder buffer, Vec3d p, int r, int g, int b, int a) {
        buffer.pos(p.x, p.y, p.z).color(r, g, b, a).endVertex();
    }

    private static final class ArcFrame {
        private final Vec3d start;
        private final Vec3d end;
        private final Vec3d forward;
        private final Vec3d sideways;
        private int age;

        private ArcFrame(Vec3d start, Vec3d end, Vec3d forward) {
            this.start = start;
            this.end = end;
            this.forward = forward;
            this.sideways = new Vec3d(forward.z, 0, -forward.x);
        }

        private void draw(BufferBuilder buffer, RenderManager camera, float partialTicks) {
            double fraction = Math.min(1, Math.max(0, age - 1 + partialTicks));
            Vec3d center = start.add(end.subtract(start).scale(fraction))
                    .subtract(camera.viewerPosX, camera.viewerPosY, camera.viewerPosZ);
            double step = 2 * TraitFrostFreeze.HALF_WIDTH / TraitFrostFreeze.SEGMENTS;
            for (int i = 0; i < TraitFrostFreeze.SEGMENTS; i++) {
                double left = -TraitFrostFreeze.HALF_WIDTH + i * step;
                double right = left + step;
                Vec3d a = center.add(sideways.scale(left)).subtract(forward.scale(TraitFrostFreeze.backOffset(left)));
                Vec3d b = center.add(sideways.scale(right)).subtract(forward.scale(TraitFrostFreeze.backOffset(right)));
                Vec3d trailA = a.subtract(forward.scale(trail(left)));
                Vec3d trailB = b.subtract(forward.scale(trail(right)));
                vertex(buffer, a, 204, 248, 255, 245);
                vertex(buffer, b, 204, 248, 255, 245);
                vertex(buffer, trailB, 40, 119, 242, 0);
                vertex(buffer, trailA, 40, 119, 242, 0);
                vertex(buffer, a.add(0, 0.075, 0), 83, 187, 255, 0);
                vertex(buffer, b.add(0, 0.075, 0), 83, 187, 255, 0);
                vertex(buffer, b.add(0, -0.035, 0), 172, 233, 255, 215);
                vertex(buffer, a.add(0, -0.035, 0), 172, 233, 255, 215);
            }
        }

        private double trail(double side) {
            return 0.06 + 0.6 * (1 - Math.abs(side) / TraitFrostFreeze.HALF_WIDTH);
        }
    }
}
