package com.smd.tcongreedyaddon.traits.something;

import com.smd.tcongreedyaddon.util.ToolAttackHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.AbstractTrait;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TraitFrostFreeze extends AbstractTrait {
    public static final String ID = "frost_freeze";
    public static final double HALF_WIDTH = 2.5;
    public static final double ARC_DEPTH = 0.65;
    public static final int SEGMENTS = 24;
    private static final double RANGE = 10.0;
    private static final double SPEED = 0.75;
    private static final double HALF_HEIGHT = 0.35;
    private static final int COOLDOWN = 60;
    private static final int EFFECT_DURATION = 120;
    private static final String MARK = "tcongreedyaddon.frost_freeze";
    private static final List<String> ICE_EFFECTS = Arrays.asList(
            "twilightforest:frosted", "netherex:frozen", "netherex:frostbitten",
            "gaiapro:forst", "mowziesmobs:frozen", "farmers_future_delight:freezing",
            "lycanitesmobs:freezeaura");
    private static final List<String> OTHER_EFFECTS = Arrays.asList(
            "minecraft:slowness", "tiths:paralysed", "thebetweenlands:effect_lumbering",
            "lycanitesmobs:paralysis");

    private final Map<World, List<Arc>> arcs = new IdentityHashMap<>();
    private final Map<UUID, Integer> cooldownUntil = new HashMap<>();

    public TraitFrostFreeze() {
        super(ID, 0x86DBFF);
    }

    public static boolean canCast(ItemStack stack) {
        return stack.getItem() instanceof ToolCore && stack.hasTagCompound() && !ToolHelper.isBroken(stack)
                && TinkerUtil.getTraitsOrdered(stack)
                .stream().anyMatch(trait -> ID.equals(trait.getIdentifier()));
    }

    public void cast(EntityPlayerMP player) {
        ItemStack held = player.getHeldItemMainhand();
        if (player.hasDisconnected() || !player.isEntityAlive() || player.isSpectator() || !canCast(held)) {
            return;
        }
        int tick = player.getServerWorld().getMinecraftServer().getTickCounter();
        UUID playerId = player.getUniqueID();
        if (cooldownUntil.getOrDefault(playerId, tick) > tick) {
            return;
        }

        Arc arc = new Arc(player, held);
        cooldownUntil.put(playerId, tick + COOLDOWN);
        player.swingArm(EnumHand.MAIN_HAND);
        CombatTraitNetwork.confirmFrostSwing(player);
        ToolHelper.damageTool(held, 2, player);
        player.inventory.markDirty();
        arcs.computeIfAbsent(arc.world, world -> new ArrayList<>()).add(arc);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        List<Arc> flying = arcs.get(event.world);
        if (flying != null) {
            flying.removeIf(arc -> !arc.tick());
            if (flying.isEmpty()) {
                arcs.remove(event.world);
            }
        }

        WorldServer world = (WorldServer) event.world;
        if (world.provider.getDimension() == 0) {
            int tick = world.getMinecraftServer().getTickCounter();
            cooldownUntil.values().removeIf(until -> until <= tick);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        arcs.remove(event.getWorld());
        if (!event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) {
            cooldownUntil.clear();
        }
    }

    public static double backOffset(double side) {
        double fraction = side / HALF_WIDTH;
        return ARC_DEPTH * fraction * fraction;
    }

    private static void applyEffects(EntityLivingBase target, boolean burst) {
        List<Potion> pool = new ArrayList<>();
        addRegisteredEffects(pool, ICE_EFFECTS);
        if (!burst) {
            addRegisteredEffects(pool, OTHER_EFFECTS);
        }
        Collections.shuffle(pool, target.getRNG());
        for (int i = 0; i < Math.min(burst ? 3 : 1, pool.size()); i++) {
            target.addPotionEffect(new PotionEffect(pool.get(i), EFFECT_DURATION, 0));
        }
    }

    private static void addRegisteredEffects(List<Potion> pool, List<String> ids) {
        for (String id : ids) {
            Potion potion = Potion.REGISTRY.getObject(new ResourceLocation(id));
            if (potion != null) {
                pool.add(potion);
            }
        }
    }

    private static final class Arc {
        private final EntityPlayerMP player;
        private final WorldServer world;
        private final ItemStack held;
        private final ItemStack snapshot;
        private final Vec3d origin;
        private final Vec3d forward;
        private final Vec3d sideways;
        private final float attackDamage;
        private final boolean critical;
        private final Set<UUID> touched = new HashSet<>();
        private double travelled;

        private Arc(EntityPlayerMP player, ItemStack held) {
            this.player = player;
            this.world = player.getServerWorld();
            this.held = held;
            this.snapshot = ReassemblyGroups.snapshot(held);
            this.origin = new Vec3d(player.posX, player.posY + player.getEyeHeight() * 0.65, player.posZ);
            double yaw = Math.toRadians(player.rotationYaw);
            this.forward = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
            this.sideways = new Vec3d(forward.z, 0, -forward.x);
            this.attackDamage = (float) player.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            this.critical = player.fallDistance > 0 && !player.onGround && !player.isOnLadder()
                    && !player.isInWater() && !player.isPotionActive(MobEffects.BLINDNESS) && !player.isRiding();
        }

        private boolean tick() {
            if (player.world != world || !player.isEntityAlive() || player.hasDisconnected()) {
                return false;
            }
            Vec3d start = origin.add(forward.scale(travelled));
            double nextDistance = Math.min(RANGE, travelled + SPEED);
            Vec3d end = origin.add(forward.scale(nextDistance));
            RayTraceResult wall = world.rayTraceBlocks(start, end, false, true, false);
            if (wall != null) {
                end = wall.hitVec;
            }

            double advance = end.subtract(start).dotProduct(forward);
            if (advance <= 0) {
                return false;
            }
            CombatTraitNetwork.showFrostArc(world, player.getEntityId(), start, end, forward);
            AxisAlignedBB bounds = new AxisAlignedBB(start.x, start.y, start.z, end.x, end.y, end.z)
                    .grow(HALF_WIDTH + ARC_DEPTH, HALF_HEIGHT, HALF_WIDTH + ARC_DEPTH);
            for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, bounds)) {
                if (target != player && target.isEntityAlive() && target.canBeAttackedWithItem()
                        && (!(target instanceof EntityPlayer) || player.canAttackPlayer((EntityPlayer) target))
                        && intersects(target.getEntityBoundingBox(), start, advance)
                        && touched.add(target.getUniqueID())) {
                    hit(target);
                }
            }

            travelled = nextDistance;
            return wall == null && travelled < RANGE;
        }

        private boolean intersects(AxisAlignedBB box, Vec3d start, double advance) {
            if (box.minY > start.y + HALF_HEIGHT || box.maxY < start.y - HALF_HEIGHT) {
                return false;
            }
            double x = (box.minX + box.maxX) * 0.5 - start.x;
            double z = (box.minZ + box.maxZ) * 0.5 - start.z;
            double radiusX = (box.maxX - box.minX) * 0.5;
            double radiusZ = (box.maxZ - box.minZ) * 0.5;
            double along = x * forward.x + z * forward.z;
            double across = x * sideways.x + z * sideways.z;
            double alongRadius = radiusX * Math.abs(forward.x) + radiusZ * Math.abs(forward.z);
            double acrossRadius = radiusX * Math.abs(sideways.x) + radiusZ * Math.abs(sideways.z);
            double width = 2 * HALF_WIDTH / SEGMENTS;

            for (int i = 0; i < SEGMENTS; i++) {
                double left = -HALF_WIDTH + i * width;
                double right = left + width;
                double near = -Math.max(backOffset(left), backOffset(right));
                double far = advance - Math.min(backOffset(left), backOffset(right));
                if (across + acrossRadius < left || across - acrossRadius > right
                        || along + alongRadius < near || along - alongRadius > far) {
                    continue;
                }
                double mid = (near + far) * 0.5;
                double side = (left + right) * 0.5;
                double length = (far - near) * 0.5;
                double halfWidth = width * 0.5;
                if (Math.abs(x - mid * forward.x - side * sideways.x)
                        <= radiusX + length * Math.abs(forward.x) + halfWidth * Math.abs(sideways.x)
                        && Math.abs(z - mid * forward.z - side * sideways.z)
                        <= radiusZ + length * Math.abs(forward.z) + halfWidth * Math.abs(sideways.z)) {
                    return true;
                }
            }
            return false;
        }

        private void hit(EntityLivingBase target) {
            DamageSource source = DamageSource.causePlayerDamage(player);
            if (target.isEntityInvulnerable(source) || !ForgeHooks.onPlayerAttackTarget(player, target)) {
                return;
            }

            int stage = target.getEntityData().getInteger(MARK);
            if (stage == 2) {
                target.getEntityData().removeTag(MARK);
                applyEffects(target, true);
                return;
            }

            ItemStack weapon = player.getHeldItemMainhand() == held && !ToolHelper.isBroken(held) ? held : snapshot;
            if (!ToolAttackHelper.attackArc(weapon, (ToolCore) weapon.getItem(), player, target,
                    source, attackDamage, critical, 1.1F) || !target.isEntityAlive()) {
                return;
            }
            int nextStage = stage == 1 ? 2 : 1;
            target.getEntityData().setInteger(MARK, nextStage);
            if (nextStage == 1) {
                applyEffects(target, false);
            }
        }
    }
}
