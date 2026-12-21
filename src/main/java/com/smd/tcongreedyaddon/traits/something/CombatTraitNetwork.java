package com.smd.tcongreedyaddon.traits.something;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.plugin.reassembly.CombatTraitsModule;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CombatTraitNetwork {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("tcongreedy_combat");
    private static final Map<UUID, Draw> DRAWS = new HashMap<>();
    private static long nextTicket;

    public static void register(TraitFrostFreeze frostFreeze) {
        CHANNEL.registerMessage((IMessageHandler<Request, IMessage>) (message, context) -> {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> handle(player, message));
            return null;
        }, Request.class, 0, Side.SERVER);
        CHANNEL.registerMessage((IMessageHandler<Pool, IMessage>) (message, context) -> {
            TConGreedyAddon.proxy.receiveReassemblyPool(message.ticket, message.ids);
            return null;
        }, Pool.class, 1, Side.CLIENT);
        CHANNEL.registerMessage((IMessageHandler<ArcVisual, IMessage>) (message, context) -> {
            TConGreedyAddon.proxy.receiveThermalArc(message.dimension, message.x, message.y, message.z);
            return null;
        }, ArcVisual.class, 2, Side.CLIENT);
        CHANNEL.registerMessage((IMessageHandler<FrostRequest, IMessage>) (message, context) -> {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> frostFreeze.cast(player));
            return null;
        }, FrostRequest.class, 3, Side.SERVER);
        CHANNEL.registerMessage((IMessageHandler<FrostVisual, IMessage>) (message, context) -> {
            TConGreedyAddon.proxy.receiveFrostArc(message.dimension, message.caster, message.start, message.end, message.forward);
            return null;
        }, FrostVisual.class, 4, Side.CLIENT);
        CHANNEL.registerMessage((IMessageHandler<FrostSwing, IMessage>) (message, context) -> {
            TConGreedyAddon.proxy.receiveFrostSwing();
            return null;
        }, FrostSwing.class, 5, Side.CLIENT);
    }

    public static void requestFrostFreeze() {
        CHANNEL.sendToServer(new FrostRequest());
    }

    public static void showFrostArc(WorldServer world, int caster, Vec3d start, Vec3d end, Vec3d forward) {
        FrostVisual message = new FrostVisual();
        message.dimension = world.provider.getDimension();
        message.caster = caster;
        message.start = start;
        message.end = end;
        message.forward = forward;
        CHANNEL.sendToAllAround(message, new NetworkRegistry.TargetPoint(message.dimension, end.x, end.y, end.z, 64));
    }

    public static void confirmFrostSwing(EntityPlayerMP player) {
        CHANNEL.sendTo(new FrostSwing(), player);
    }

    public static void request(long ticket, int[] order) {
        Request request = new Request();
        request.ticket = ticket;
        request.order = order;
        CHANNEL.sendToServer(request);
    }

    public static void showArc(WorldServer world, double x, double y, double z) {
        ArcVisual message = new ArcVisual();
        message.dimension = world.provider.getDimension();
        message.x = x;
        message.y = y;
        message.z = z;
        CHANNEL.sendToAllAround(message, new NetworkRegistry.TargetPoint(message.dimension, x, y, z, 40));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.player.world.isRemote) {
            DRAWS.remove(event.player.getUniqueID());
        }
    }

    private static void handle(EntityPlayerMP player, Request request) {
        if (player.hasDisconnected() || !player.isEntityAlive() || player.isSpectator()) {
            return;
        }
        UUID id = player.getUniqueID();
        Draw previous = DRAWS.get(id);
        if (request.ticket != 0 && (previous == null || request.ticket != previous.ticket)) {
            return;
        }
        ItemStack tool = request.ticket == 0 ? ReassemblyGroups.heldItem(player) : previous.tool;
        if (tool.isEmpty() || !ReassemblyGroups.hasTrait(tool)
                || (tool != player.getHeldItemMainhand() && tool != player.getHeldItemOffhand())) {
            return;
        }
        if (request.order != null) {
            if (request.ticket != 0 && previous.ids.size() == ReassemblyGroups.DRAW_SIZE) {
                List<String> order = applyOrder(previous.ids, request.order);
                if (!order.isEmpty()) {
                    ReassemblyGroups.save(tool, order);
                    player.inventory.markDirty();
                    player.openContainer.detectAndSendChanges();
                    DRAWS.remove(id);
                    player.sendStatusMessage(new TextComponentTranslation("gui.tcongreedyaddon.reassembly.saved"), true);
                }
            }
            return;
        }

        long now = System.nanoTime();
        if (previous != null && previous.tool == tool && now - previous.created < 250_000_000L) {
            sendPool(previous, player);
            return;
        }
        Draw draw = new Draw(tool, ++nextTicket, ReassemblyGroups.draw(
                CombatTraitsModule.getTraitPool(ReassemblyGroups.isReassemblyArmor(tool)), tool, player.getRNG()), now);
        DRAWS.put(id, draw);
        sendPool(draw, player);
    }

    private static void sendPool(Draw draw, EntityPlayerMP player) {
        Pool pool = new Pool();
        pool.ticket = draw.ticket;
        pool.ids = draw.ids;
        CHANNEL.sendTo(pool, player);
    }

    static List<String> applyOrder(List<String> pool, int[] order) {
        if (pool.size() != ReassemblyGroups.DRAW_SIZE || order.length != ReassemblyGroups.DRAW_SIZE) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>(order.length);
        boolean[] used = new boolean[order.length];
        for (int index : order) {
            if (index < 0 || index >= pool.size() || used[index]) {
                return Collections.emptyList();
            }
            used[index] = true;
            result.add(pool.get(index));
        }
        return result;
    }

    private static final class Draw {
        private final ItemStack tool;
        private final long ticket;
        private final List<String> ids;
        private final long created;

        private Draw(ItemStack tool, long ticket, List<String> ids, long created) {
            this.tool = tool;
            this.ticket = ticket;
            this.ids = ids;
            this.created = created;
        }
    }

    public static final class Request implements IMessage {
        private long ticket;
        private int[] order;

        @Override
        public void fromBytes(ByteBuf bytes) {
            ticket = bytes.readLong();
            if (bytes.readBoolean()) {
                order = new int[ReassemblyGroups.DRAW_SIZE];
                for (int i = 0; i < order.length; i++) {
                    order[i] = bytes.readUnsignedByte();
                }
            }
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeLong(ticket);
            bytes.writeBoolean(order != null);
            if (order != null) {
                for (int index : order) {
                    bytes.writeByte(index);
                }
            }
        }
    }

    public static final class Pool implements IMessage {
        private long ticket;
        private List<String> ids;

        @Override
        public void fromBytes(ByteBuf bytes) {
            ticket = bytes.readLong();
            ids = new ArrayList<>();
            if (bytes.readBoolean()) {
                for (int i = 0; i < ReassemblyGroups.DRAW_SIZE; i++) {
                    ids.add(ByteBufUtils.readUTF8String(bytes));
                }
            }
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeLong(ticket);
            bytes.writeBoolean(!ids.isEmpty());
            for (String id : ids) {
                ByteBufUtils.writeUTF8String(bytes, id);
            }
        }
    }

    public static final class FrostRequest implements IMessage {
        @Override
        public void fromBytes(ByteBuf bytes) {}

        @Override
        public void toBytes(ByteBuf bytes) {}
    }

    public static final class FrostVisual implements IMessage {
        private int dimension;
        private int caster;
        private Vec3d start;
        private Vec3d end;
        private Vec3d forward;

        @Override
        public void fromBytes(ByteBuf bytes) {
            dimension = bytes.readInt();
            caster = bytes.readInt();
            start = readVector(bytes);
            end = readVector(bytes);
            forward = new Vec3d(bytes.readDouble(), 0, bytes.readDouble());
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeInt(dimension);
            bytes.writeInt(caster);
            writeVector(bytes, start);
            writeVector(bytes, end);
            bytes.writeDouble(forward.x);
            bytes.writeDouble(forward.z);
        }

        private static Vec3d readVector(ByteBuf bytes) {
            return new Vec3d(bytes.readDouble(), bytes.readDouble(), bytes.readDouble());
        }

        private static void writeVector(ByteBuf bytes, Vec3d vector) {
            bytes.writeDouble(vector.x);
            bytes.writeDouble(vector.y);
            bytes.writeDouble(vector.z);
        }
    }

    public static final class FrostSwing implements IMessage {
        @Override
        public void fromBytes(ByteBuf bytes) {}

        @Override
        public void toBytes(ByteBuf bytes) {}
    }

    public static final class ArcVisual implements IMessage {
        private int dimension;
        private double x;
        private double y;
        private double z;

        @Override
        public void fromBytes(ByteBuf bytes) {
            dimension = bytes.readInt();
            x = bytes.readDouble();
            y = bytes.readDouble();
            z = bytes.readDouble();
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeInt(dimension);
            bytes.writeDouble(x);
            bytes.writeDouble(y);
            bytes.writeDouble(z);
        }
    }
}
