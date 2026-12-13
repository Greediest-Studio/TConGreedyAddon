package com.smd.tcongreedyaddon.traits.something;

import com.smd.tcongreedyaddon.util.ToolAttackHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.world.WorldEvent;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.AbstractTrait;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TraitThermalCoating extends AbstractTrait {
    public static final String ID = "thermal_coating";
    public static final int DURATION = 8;
    public static final double RADIUS = 4.0;
    private static final ResourceLocation PARALYSED = new ResourceLocation("tiths", "paralysed");
    private static boolean arcHit;

    private final Map<World, List<Arc>> waves = new IdentityHashMap<>();

    public TraitThermalCoating() {
        super(ID, 0x409BFF);
    }

    public static boolean isArcHit() {
        return arcHit;
    }

    @Override
    public void afterHit(ItemStack stack, EntityLivingBase attacker, EntityLivingBase target,
            float damageDealt, boolean critical, boolean hit) {
        if (!hit || arcHit || !(attacker instanceof EntityPlayerMP) || !(stack.getItem() instanceof ToolCore)) {
            return;
        }
        float damage = (float) attacker.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        Arc arc = new Arc((EntityPlayerMP) attacker, ReassemblyGroups.snapshot(stack), target, damage, critical);
        waves.computeIfAbsent(attacker.world, world -> new ArrayList<>()).add(arc);
        CombatTraitNetwork.showArc(arc.world, arc.x, arc.y, arc.z);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        List<Arc> active = waves.get(event.world);
        if (active == null) {
            return;
        }
        for (Iterator<Arc> it = active.iterator(); it.hasNext();) {
            Arc arc = it.next();
            if (!arc.tick()) {
                it.remove();
            }
        }
        if (active.isEmpty()) {
            waves.remove(event.world);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            waves.remove(event.getWorld());
        }
    }

    private static final class Arc {
        private final EntityPlayerMP player;
        private final WorldServer world;
        private final ItemStack tool;
        private final float attackDamage;
        private final boolean critical;
        private final double x;
        private final double y;
        private final double z;
        private final Set<Integer> touched = new HashSet<>();
        private int age;

        private Arc(EntityPlayerMP player, ItemStack tool, EntityLivingBase target, float attackDamage, boolean critical) {
            this.player = player;
            this.world = player.getServerWorld();
            this.tool = tool;
            this.attackDamage = attackDamage;
            this.critical = critical;
            this.x = target.posX;
            AxisAlignedBB targetBounds = target.getEntityBoundingBox();
            this.y = (targetBounds.minY + targetBounds.maxY) * 0.5;
            this.z = target.posZ;
        }

        private boolean tick() {
            if (player.world != world || !player.isEntityAlive() || player.hasDisconnected()) {
                return false;
            }
            double inner = age * RADIUS / DURATION;
            double outer = ++age * RADIUS / DURATION;
            AxisAlignedBB bounds = new AxisAlignedBB(x - outer, y - 0.6, z - outer,
                    x + outer, y + 0.6, z + outer);
            for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, bounds)) {
                if (target == player || !target.isEntityAlive() || !target.canBeAttackedWithItem()
                        || (target instanceof EntityPlayer && !player.canAttackPlayer((EntityPlayer) target))
                        || !intersects(target.getEntityBoundingBox(), inner, outer)
                        || !touched.add(target.getEntityId())) {
                    continue;
                }
                hit(target);
            }
            return age < DURATION;
        }

        private boolean intersects(AxisAlignedBB box, double inner, double outer) {
            double nearX = Math.max(0, Math.max(box.minX - x, x - box.maxX));
            double nearZ = Math.max(0, Math.max(box.minZ - z, z - box.maxZ));
            double farX = Math.max(Math.abs(box.minX - x), Math.abs(box.maxX - x));
            double farZ = Math.max(Math.abs(box.minZ - z), Math.abs(box.maxZ - z));
            return nearX * nearX + nearZ * nearZ <= outer * outer
                    && farX * farX + farZ * farZ >= inner * inner;
        }

        private void hit(EntityLivingBase target) {
            int resistance = target.hurtResistantTime;
            arcHit = true;
            try {
                // The wave is a separate hit, including when it touches the original target.
                target.hurtResistantTime = 0;
                if (ToolAttackHelper.attackArc(tool, (ToolCore) tool.getItem(), player, target,
                        DamageSource.causePlayerDamage(player), attackDamage, critical)) {
                    Potion potion = Potion.REGISTRY.getObject(PARALYSED);
                    if (potion != null && target.isEntityAlive()) {
                        target.addPotionEffect(new PotionEffect(potion, 100, 0));
                    }
                }
            } finally {
                target.hurtResistantTime = Math.max(resistance, target.hurtResistantTime);
                arcHit = false;
            }
        }
    }
}
