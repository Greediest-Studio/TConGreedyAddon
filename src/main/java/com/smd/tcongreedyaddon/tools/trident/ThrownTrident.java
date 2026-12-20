package com.smd.tcongreedyaddon.tools.trident;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import slimeknights.tconstruct.library.entity.EntityProjectileBase;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.traits.IProjectileTrait;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TinkerUtil;
import slimeknights.tconstruct.library.utils.TagUtil;

import java.util.List;
import java.util.UUID;

public final class ThrownTrident extends EntityProjectileBase {
    private static final DataParameter<ItemStack> WEAPON =
            EntityDataManager.createKey(ThrownTrident.class, DataSerializers.ITEM_STACK);
    private static final DataParameter<Boolean> RETURNING =
            EntityDataManager.createKey(ThrownTrident.class, DataSerializers.BOOLEAN);
    private UUID owner;
    private EnumHand hand = EnumHand.MAIN_HAND;
    private int flightTicks;
    private boolean impacted;
    private boolean recalled;
    private int orbitTicks;
    private int loyalty;
    private int channeling;
    private final int[] materialColors = new int[TinkerTrident.HANDLE + 1];
    private int chromasteelParts;

    public ThrownTrident(World world) {
        super(world);
    }

    ThrownTrident(World world, EntityPlayer player, ItemStack stack, EnumHand hand) {
        super(world, player.posX, player.posY + player.getEyeHeight() - 0.1D, player.posZ);
        shootingEntity = player;
        dataManager.set(WEAPON, stack);
        for (IProjectileTrait trait : tinkerProjectile.getProjectileTraits()) {
            trait.onLaunch(this, world, player);
        }
        owner = player.getUniqueID();
        this.hand = hand;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(WEAPON, ItemStack.EMPTY);
        dataManager.register(RETURNING, false);
    }

    public ItemStack weapon() {
        return dataManager.get(WEAPON);
    }

    int getMaterialColor(int index) {
        return materialColors[index];
    }

    int getChromasteelParts() {
        return chromasteelParts;
    }

    static int chromasteelParts(NBTTagList materials) {
        int parts = 0;
        for (int index = 0; index <= TinkerTrident.HANDLE; index++) {
            if ("chromasteel".equals(materials.getStringTagAt(index))) {
                parts |= 1 << index;
            }
        }
        return parts;
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (WEAPON.equals(key) && tinkerProjectile != null) {
            ItemStack stack = weapon();
            tinkerProjectile.setItemStack(stack.getItem() instanceof TinkerTrident
                    ? ((TinkerTrident) stack.getItem()).projectileStack(stack) : stack);
            if (world.isRemote) {
                NBTTagList materials = TagUtil.getBaseMaterialsTagList(stack);
                chromasteelParts = chromasteelParts(materials);
                for (int index = 0; index < materialColors.length; index++) {
                    materialColors[index] = TinkerRegistry.getMaterial(materials.getStringTagAt(index)).materialTextColor;
                }
            } else {
                loyalty = TridentModifier.power(stack, TridentModifier.LOYALTY);
                channeling = TridentModifier.power(stack, TridentModifier.CHANNELING);
            }
        }
    }

    @Override
    protected ItemStack getArrowStack() {
        return weapon().copy();
    }

    @Override
    public void onUpdate() {
        if (!world.isRemote) {
            if (weapon().isEmpty()) {
                setDead();
                return;
            }
            if (shootingEntity == null || shootingEntity.isDead || shootingEntity.world != world) {
                shootingEntity = owner == null ? null : ((WorldServer) world).getEntityFromUuid(owner);
            }
            boolean recallDue = loyalty == 5 && flightTicks >= 40 && !recalled;
            if (loyalty > 0 && (impacted || inGround || recallDue || dataManager.get(RETURNING))) {
                EntityPlayer player = shootingEntity instanceof EntityPlayer ? (EntityPlayer) shootingEntity : null;
                if (player == null || player.world != world || !player.isEntityAlive() || player.isSpectator()
                        || (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).hasDisconnected())) {
                    dropOnInterruptedReturn();
                    return;
                }
                if (recallDue) {
                    if (returnTo(player, true)) {
                        return;
                    }
                    recalled = true;
                    impacted = true;
                    setPosition(player.posX + 1, player.posY + player.getEyeHeight(), player.posZ);
                    velocityChanged = true;
                }
                if (!dataManager.get(RETURNING)) {
                    impacted = true;
                    dataManager.set(RETURNING, true);
                    velocityChanged = true;
                    playSound(TinkerTrident.sound("return"), 1, 1);
                }
                Vec3d offset = player.getPositionEyes(1).subtract(getPositionVector());
                double distanceSquared = offset.lengthSquared();
                if (recalled || distanceSquared < 1) {
                    if (!recallDue && returnTo(player, true)) {
                        return;
                    }
                    double angle = ++orbitTicks * 0.25D;
                    setReturnVelocity(offset.x + Math.cos(angle), offset.y - 0.25D, offset.z + Math.sin(angle));
                } else {
                    Vec3d acceleration = offset.normalize().scale(0.05D * loyalty);
                    double x = motionX * 0.95D + acceleration.x;
                    double y = motionY * 0.95D + acceleration.y;
                    double z = motionZ * 0.95D + acceleration.z;
                    if (x * x + y * y + z * z >= distanceSquared) {
                        setReturnVelocity(offset.x, offset.y, offset.z);
                    } else {
                        setReturnVelocity(x, y, z);
                    }
                }
            }
            flightTicks++;
        }
        if (dataManager.get(RETURNING)) {
            onEntityUpdate();
            noClip = true;
            inGround = false;
            arrowShake = 0;
            prevRotationYaw = rotationYaw;
            prevRotationPitch = rotationPitch;
            rotationYaw = (float) Math.toDegrees(Math.atan2(motionX, motionZ));
            rotationPitch = (float) Math.toDegrees(Math.atan2(motionY, Math.hypot(motionX, motionZ)));
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        } else {
            super.onUpdate();
            if (isInWater() && !inGround) {
                motionX /= 0.6D;
                motionZ /= 0.6D;
                motionY = (motionY + getGravity()) / 0.6D - getGravity();
            }
        }
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        // Tinkers projectiles normally ignore velocity packets. Return steering is server-side.
        if (dataManager.get(RETURNING)) {
            setReturnVelocity(x, y, z);
        }
    }

    private void setReturnVelocity(double x, double y, double z) {
        motionX = x;
        motionY = y;
        motionZ = z;
    }

    private void dropOnInterruptedReturn() {
        if (pickupStatus == PickupStatus.ALLOWED) {
            entityDropItem(getArrowStack(), 0.1F);
        }
        setDead();
    }

    private boolean returnTo(EntityPlayer player, boolean preferHand) {
        if (pickupStatus == PickupStatus.CREATIVE_ONLY) {
            setDead();
            return true;
        }
        if (pickupStatus != PickupStatus.ALLOWED) {
            return false;
        }
        if (preferHand && player.getHeldItem(hand).isEmpty()) {
            player.setHeldItem(hand, getArrowStack());
        } else {
            int slot = player.inventory.getFirstEmptyStack();
            if (slot < 0) {
                return false;
            }
            player.inventory.setInventorySlotContents(slot, getArrowStack());
        }
        finishPickup(player);
        return true;
    }

    private void finishPickup(EntityPlayer player) {
        player.inventory.markDirty();
        player.onItemPickup(this, 1);
        setDead();
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (!world.isRemote && (inGround || dataManager.get(RETURNING)) && arrowShake <= 0
                && (owner == null || owner.equals(player.getUniqueID()))) {
            returnTo(player, false);
        }
    }

    @Override
    protected Entity findEntityOnPath(Vec3d start, Vec3d end) {
        return impacted ? null : super.findEntityOnPath(start, end);
    }

    @Override
    public void onHitBlock(RayTraceResult hit) {
        impact(hit);
        super.onHitBlock(hit);
    }

    @Override
    public void onHitEntity(RayTraceResult hit) {
        impact(hit);
        motionX *= -0.01D;
        motionY *= -0.1D;
        motionZ *= -0.01D;
        playSound(TinkerTrident.sound("hit"), 1, 1);
    }

    private void impact(RayTraceResult hit) {
        if (!world.isRemote && !impacted) {
            impacted = true;
            Entity target = hit.entityHit;
            if (target != null && weapon().getItem() instanceof TinkerTrident) {
                TinkerTrident trident = (TinkerTrident) weapon().getItem();
                ItemStack projectile = tinkerProjectile.getItemStack();
                float baseDamage = trident.rangedDamage(weapon());
                float damage = baseDamage;
                List<ITrait> traits = TinkerUtil.getTraitsOrdered(projectile);
                EntityLivingBase attacker = shootingEntity instanceof EntityLivingBase
                        ? (EntityLivingBase) shootingEntity : null;
                if (attacker != null && target instanceof EntityLivingBase) {
                    EntityLivingBase living = (EntityLivingBase) target;
                    for (ITrait trait : traits) {
                        damage = trait.damage(projectile, attacker, living, baseDamage, damage, false);
                    }
                    for (ITrait trait : traits) {
                        int hurtResistance = living.hurtResistantTime;
                        trait.onHit(projectile, attacker, living, damage, false);
                        living.hurtResistantTime = hurtResistance;
                    }
                }
                float before = target instanceof EntityLivingBase ? ((EntityLivingBase) target).getHealth() : 0;
                if (target.attackEntityFrom(new EntityDamageSourceIndirect("trident", this,
                        shootingEntity == null ? this : shootingEntity).setProjectile(), damage)
                        && attacker != null) {
                    for (IProjectileTrait trait : tinkerProjectile.getProjectileTraits()) {
                        trait.afterHit(this, world, projectile, attacker, target, getSpeed());
                    }
                    if (target instanceof EntityLivingBase) {
                        EntityLivingBase living = (EntityLivingBase) target;
                        for (ITrait trait : traits) {
                            trait.afterHit(projectile, attacker, living, before - living.getHealth(),
                                    false, !living.isEntityAlive());
                        }
                    }
                }
            }
            BlockPos pos = target == null ? hit.getBlockPos().offset(hit.sideHit) : target.getPosition();
            if (channeling > 0 && world.isThundering() && world.canSeeSky(pos) && rand.nextInt(5) < channeling) {
                world.addWeatherEffect(new EntityLightningBolt(world, pos.getX() + 0.5D, pos.getY(),
                        pos.getZ() + 0.5D, false));
                playSound(TinkerTrident.sound("thunder"), 5, 1);
            }
        }
        impacted = true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Weapon", weapon().writeToNBT(new NBTTagCompound()));
        if (owner != null) {
            tag.setUniqueId("Owner", owner);
        }
        tag.setBoolean("OffHand", hand == EnumHand.OFF_HAND);
        tag.setInteger("FlightTicks", flightTicks);
        tag.setBoolean("Impacted", impacted);
        tag.setBoolean("Recalled", recalled);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataManager.set(WEAPON, new ItemStack(tag.getCompoundTag("Weapon")));
        owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        hand = tag.getBoolean("OffHand") ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        flightTicks = tag.getInteger("FlightTicks");
        impacted = tag.getBoolean("Impacted");
        recalled = tag.getBoolean("Recalled");
    }
}
