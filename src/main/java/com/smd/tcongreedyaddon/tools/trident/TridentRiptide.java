package com.smd.tcongreedyaddon.tools.trident;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import slimeknights.tconstruct.library.utils.ToolHelper;

import java.util.Map;
import java.util.WeakHashMap;

public final class TridentRiptide {
    private static final int DURATION = 20;
    private static final Map<EntityPlayer, Dash> ACTIVE = new WeakHashMap<>();
    private static final Map<EntityPlayer, Dash> CLIENT_ACTIVE = new WeakHashMap<>();

    private TridentRiptide() {}

    static void start(EntityPlayer player, EnumHand hand, ItemStack stack) {
        Dash dash = new Dash(hand, stack, player.getEntityBoundingBox());
        if (player.world.isRemote) {
            CLIENT_ACTIVE.put(player, dash);
        } else {
            ACTIVE.put(player, dash);
            FfdRiptideVisuals.sync(player, DURATION);
        }
    }

    static boolean isDashing(EntityPlayer player, EnumHand hand) {
        Dash dash = CLIENT_ACTIVE.get(player);
        return dash != null && dash.hand == hand;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        if (player.world.isRemote) {
            Dash visual = CLIENT_ACTIVE.get(player);
            if (visual != null && (--visual.ticks == 0 || !player.isEntityAlive() || player.collidedHorizontally)) {
                CLIENT_ACTIVE.remove(player);
            }
            return;
        }
        Dash dash = ACTIVE.get(player);
        if (dash == null) {
            return;
        }
        if (!player.isEntityAlive() || player.isRiding() || player.getHeldItem(dash.hand) != dash.stack) {
            stop(player);
            return;
        }
        AxisAlignedBB current = player.getEntityBoundingBox();
        for (EntityLivingBase target : player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                dash.previous.union(current), target -> target != player && target.isEntityAlive()
                        && target.canBeCollidedWith() && !target.isRidingSameEntity(player))) {
            if (ToolHelper.attackEntity(dash.stack, (TinkerTrident) dash.stack.getItem(), player, target)) {
                player.motionX *= -0.2D;
                player.motionY *= -0.2D;
                player.motionZ *= -0.2D;
                stop(player);
                return;
            }
        }
        dash.previous = current;
        if (--dash.ticks == 0 || player.collidedHorizontally) {
            stop(player);
        }
    }

    private static void stop(EntityPlayer player) {
        ACTIVE.remove(player);
        FfdRiptideVisuals.sync(player, 0);
    }

    private static final class Dash {
        final EnumHand hand;
        final ItemStack stack;
        int ticks = DURATION;
        AxisAlignedBB previous;

        Dash(EnumHand hand, ItemStack stack, AxisAlignedBB previous) {
            this.hand = hand;
            this.stack = stack;
            this.previous = previous;
        }
    }
}
