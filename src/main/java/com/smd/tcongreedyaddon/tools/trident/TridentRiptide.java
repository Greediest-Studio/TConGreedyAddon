package com.smd.tcongreedyaddon.tools.trident;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketEntityVelocity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import slimeknights.tconstruct.library.utils.ToolHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class TridentRiptide {
    private static final int DURATION = 20;
    private static final double MAX_SWEEP_DISTANCE = 8D;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("tcongreedy_trident");
    private static final Map<EntityPlayer, Dash> ACTIVE = new WeakHashMap<>();

    private TridentRiptide() {}

    public static void registerNetwork() {
        CHANNEL.registerMessage((IMessageHandler<State, IMessage>) (message, context) -> {
            TConGreedyAddon.proxy.receiveTridentRiptide(message.dimension, message.entityId, message.hand);
            return null;
        }, State.class, 0, Side.CLIENT);
    }

    static void start(EntityPlayer player, EnumHand hand, ItemStack stack, int level) {
        Dash dash = new Dash(player, hand, stack);
        if (player.onGround) {
            double y = player.posY;
            player.move(MoverType.SELF, 0, 1.2D, 0);
            if (player.posY != y && player instanceof EntityPlayerMP) {
                player.setPositionAndUpdate(player.posX, player.posY, player.posZ);
            }
        }
        Vec3d push = player.getLookVec().scale(0.75D * (1 + level));
        player.addVelocity(push.x, push.y, push.z);
        AxisAlignedBB lifted = player.getEntityBoundingBox();
        if (!ToolHelper.isBroken(stack) && !dash.previous.equals(lifted)
                && attackFirstTarget(player, dash, lifted, dash.previous.getCenter(), lifted.getCenter())) {
            finishHit(player);
            return;
        }
        dash.previous = lifted;
        ACTIVE.put(player, dash);
        syncVelocity(player);
        syncState(player, hand);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.side != Side.SERVER || event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        Dash dash = ACTIVE.get(player);
        if (dash == null) {
            return;
        }
        if (player.world != dash.world || !player.isEntityAlive() || player.isRiding() || player.isSpectator()
                || player.getHeldItem(dash.hand) != dash.stack || ToolHelper.isBroken(dash.stack)) {
            stop(player);
            return;
        }

        AxisAlignedBB current = player.getEntityBoundingBox();
        Vec3d start = dash.previous.getCenter();
        Vec3d end = current.getCenter();
        if (start.squareDistanceTo(end) > MAX_SWEEP_DISTANCE * MAX_SWEEP_DISTANCE) {
            stop(player);
            return;
        }
        if (attackFirstTarget(player, dash, current, start, end)) {
            finishHit(player);
            return;
        }
        dash.previous = current;
        if (--dash.ticks == 0 || player.collidedHorizontally) {
            stop(player);
        }
    }

    private static void finishHit(EntityPlayer player) {
        player.motionX *= -0.2D;
        player.motionY *= -0.2D;
        player.motionZ *= -0.2D;
        syncVelocity(player);
        stop(player);
    }

    private static boolean attackFirstTarget(EntityPlayer player, Dash dash, AxisAlignedBB current, Vec3d start, Vec3d end) {
        AxisAlignedBB previous = dash.previous;
        double x = Math.max(previous.maxX - previous.minX, current.maxX - current.minX) / 2D;
        double y = Math.max(previous.maxY - previous.minY, current.maxY - current.minY) / 2D;
        double z = Math.max(previous.maxZ - previous.minZ, current.maxZ - current.minZ) / 2D;
        List<EntityLivingBase> targets = player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                previous.union(current), target -> target != player && target.isEntityAlive()
                        && target.canBeCollidedWith() && !target.isRidingSameEntity(player));
        List<Hit> hits = new ArrayList<>();
        for (EntityLivingBase target : targets) {
            AxisAlignedBB expanded = target.getEntityBoundingBox().grow(x, y, z);
            if (expanded.contains(start)) {
                hits.add(new Hit(target, 0));
            } else {
                RayTraceResult intercept = expanded.calculateIntercept(start, end);
                if (intercept != null) {
                    hits.add(new Hit(target, start.squareDistanceTo(intercept.hitVec)));
                }
            }
        }
        hits.sort(Comparator.comparingDouble(hit -> hit.distanceSquared));
        for (Hit hit : hits) {
            if (ToolHelper.attackEntity(dash.stack, (TinkerTrident) dash.stack.getItem(), player, hit.target)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (ACTIVE.containsKey(event.player)) {
            stop(event.player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.player);
    }

    private static void stop(EntityPlayer player) {
        ACTIVE.remove(player);
        syncState(player, null);
    }

    private static void syncVelocity(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).connection.sendPacket(new SPacketEntityVelocity(player));
        }
    }

    private static void syncState(EntityPlayer player, EnumHand hand) {
        if (player instanceof EntityPlayerMP) {
            State state = new State();
            state.dimension = player.dimension;
            state.entityId = player.getEntityId();
            state.hand = hand;
            CHANNEL.sendTo(state, (EntityPlayerMP) player);
            FfdRiptideVisuals.sync(player, hand == null ? 0 : DURATION);
        }
    }

    public static final class State implements IMessage {
        private int dimension;
        private int entityId;
        private EnumHand hand;

        @Override
        public void fromBytes(ByteBuf bytes) {
            dimension = bytes.readInt();
            entityId = bytes.readInt();
            int handId = bytes.readByte();
            hand = handId == 1 ? EnumHand.MAIN_HAND : handId == 2 ? EnumHand.OFF_HAND : null;
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeInt(dimension);
            bytes.writeInt(entityId);
            bytes.writeByte(hand == null ? 0 : hand == EnumHand.MAIN_HAND ? 1 : 2);
        }
    }

    private static final class Hit {
        private final EntityLivingBase target;
        private final double distanceSquared;

        private Hit(EntityLivingBase target, double distanceSquared) {
            this.target = target;
            this.distanceSquared = distanceSquared;
        }
    }

    private static final class Dash {
        private final World world;
        private final EnumHand hand;
        private final ItemStack stack;
        private int ticks = DURATION;
        private AxisAlignedBB previous;

        private Dash(EntityPlayer player, EnumHand hand, ItemStack stack) {
            this.world = player.world;
            this.hand = hand;
            this.stack = stack;
            this.previous = player.getEntityBoundingBox();
        }
    }
}
