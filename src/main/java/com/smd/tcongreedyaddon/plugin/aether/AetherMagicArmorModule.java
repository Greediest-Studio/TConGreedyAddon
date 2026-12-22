package com.smd.tcongreedyaddon.plugin.aether;

import c4.conarm.lib.ArmoryRegistry;
import c4.conarm.lib.ArmoryRegistryClient;
import c4.conarm.lib.armor.ArmorModifications;
import c4.conarm.lib.client.ArmorBuildGuiInfo;
import c4.conarm.lib.traits.IArmorAbility;
import c4.conarm.lib.traits.IArmorTrait;
import c4.conarm.lib.utils.RecipeMatchHolder;
import com.gildedgames.the_aether.api.AetherAPI;
import com.gildedgames.the_aether.api.accessories.AccessoryType;
import com.gildedgames.the_aether.api.accessories.AetherAccessory;
import com.gildedgames.the_aether.api.player.IPlayerAether;
import com.gildedgames.the_aether.api.player.util.IAccessoryInventory;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.MapMaker;
import com.google.common.collect.Multimap;
import com.smd.tcongreedyaddon.TConGreedyAddon;
import com.smd.tcongreedyaddon.Tags;
import com.smd.tcongreedyaddon.plugin.IModule;
import com.smd.tcongreedyaddon.plugin.conarm.ConArmModule;
import com.smd.tcongreedyaddon.traits.something.ReassemblyGroups;
import com.smd.tcongreedyaddon.util.MagicArmor;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.ModifierNBT;
import slimeknights.tconstruct.library.tools.Pattern;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.tools.TinkerTools;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class AetherMagicArmorModule implements IModule, MagicArmor.PlayerEquipment,
        ConArmModule.AccessoryAbilityProvider {
    private static final UUID EQUIPMENT_MODIFIER = UUID.fromString("df0c35c7-99e1-42ea-a02c-c5cf33075b77");
    // Use reference identity for weak keys so Entity#equals (entityId-based) never collides across player clones.
    private final Map<EntityPlayer, PlayerState> playerStates = new MapMaker().weakKeys().makeMap();
    private ArcaneArmor[] accessories = new ArcaneArmor[0];
    private Item magicReinforcement;

    @Override
    public String getModuleName() {
        return "aether_magic_armor";
    }

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MagicArmor.registerPlayerEquipment(this);
        ConArmModule.registerAccessoryAbilities(this);
    }

    @Override
    public Map<String, Integer> combineAbilities(EntityPlayer player, Map<String, Integer> armorAbilities) {
        IAccessoryInventory inventory = accessories(player);
        if (inventory == null || !player.isEntityAlive()) {
            return armorAbilities;
        }

        Map<String, Integer> combined = armorAbilities;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (!isActive(stack, item)) {
                continue;
            }
            NBTTagList modifiers = TagUtil.getModifiersTagList(stack);
            for (int index = 0; index < modifiers.tagCount(); index++) {
                NBTTagCompound tag = modifiers.getCompoundTagAt(index);
                IModifier modifier = TinkerRegistry.getModifier(tag.getString("identifier"));
                if (!(modifier instanceof IArmorAbility)) {
                    continue;
                }
                int level = ((IArmorAbility) modifier).getAbilityLevel(ModifierNBT.readTag(tag));
                if (level <= 0) {
                    continue;
                }
                if (combined == armorAbilities) {
                    combined = new HashMap<>(armorAbilities);
                }
                combined.merge(modifier.getIdentifier(), level, Integer::sum);
            }
        }
        return combined;
    }

    @Override
    public int getAbilityLevel(EntityPlayer player, String identifier) {
        IAccessoryInventory inventory = accessories(player);
        if (inventory == null || !player.isEntityAlive()) {
            return 0;
        }

        int total = 0;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (!isActive(stack, item)) {
                continue;
            }
            NBTTagList modifiers = TagUtil.getModifiersTagList(stack);
            for (int index = 0; index < modifiers.tagCount(); index++) {
                NBTTagCompound tag = modifiers.getCompoundTagAt(index);
                if (!identifier.equals(tag.getString("identifier"))) {
                    continue;
                }
                IModifier modifier = TinkerRegistry.getModifier(identifier);
                if (modifier instanceof IArmorAbility) {
                    int level = ((IArmorAbility) modifier).getAbilityLevel(ModifierNBT.readTag(tag));
                    if (level > 0) {
                        total += level;
                    }
                }
            }
        }
        return total;
    }

    @Override
    public void initItems(RegistryEvent.Register<Item> event) {
        IForgeRegistry<Item> registry = event.getRegistry();
        magicReinforcement = new Item()
                .setRegistryName(Tags.MOD_ID, "resist_mat_magic")
                .setTranslationKey(Tags.MOD_ID + ".resist_mat_magic")
                .setCreativeTab(TConGreedyAddon.TAB);
        registry.register(magicReinforcement);
        RecipeMatchHolder.addItem(new ModMagicProtection(), magicReinforcement);

        ArcaneArmorPart circle = registerPart(registry, "arcane_circle", 432, null, ArcaneArmorPart.Role.CIRCLE);
        ArcaneArmorPart chain = registerPart(registry, "arcane_chain", 144, null, ArcaneArmorPart.Role.CHAIN);
        accessories = new ArcaneArmor[] {
                registerArmor(registry, "arcane_necklace", "arcane_pendant", 576,
                        EntityEquipmentSlot.HEAD, AccessoryType.PENDANT, 0, circle, chain),
                registerArmor(registry, "arcane_shield", "arcane_shield_plate", 864,
                        EntityEquipmentSlot.CHEST, AccessoryType.SHIELD, 2, circle, chain),
                registerArmor(registry, "arcane_cape", "arcane_cape_panel", 720,
                        EntityEquipmentSlot.LEGS, AccessoryType.CAPE, 1, circle, chain),
                registerArmor(registry, "arcane_gloves", "arcane_bracer", 576,
                        EntityEquipmentSlot.FEET, AccessoryType.GLOVE, 6, circle, chain)
        };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(magicReinforcement, 0,
                new ModelResourceLocation(magicReinforcement.getRegistryName(), "inventory"));
    }

    private static ArcaneArmorPart registerPart(IForgeRegistry<Item> registry, String name, int cost,
            EntityEquipmentSlot slot, ArcaneArmorPart.Role role) {
        ArcaneArmorPart part = new ArcaneArmorPart(cost, slot, role);
        part.setRegistryName(Tags.MOD_ID, name);
        part.setTranslationKey(Tags.MOD_ID + "." + name);
        registry.register(part);
        ArmoryRegistry.armorParts.add(part);
        TinkerRegistry.registerToolPart(part);
        TinkerRegistry.registerStencilTableCrafting(Pattern.setTagForPart(new ItemStack(TinkerTools.pattern), part));
        return part;
    }

    private static ArcaneArmor registerArmor(IForgeRegistry<Item> registry, String name, String coreName, int coreCost,
            EntityEquipmentSlot armorSlot, AccessoryType type, int accessorySlot,
            ArcaneArmorPart circle, ArcaneArmorPart chain) {
        ArcaneArmorPart core = registerPart(registry, coreName, coreCost, armorSlot, ArcaneArmorPart.Role.BASE);
        ArcaneArmor item = new ArcaneArmor(name, armorSlot, type, accessorySlot, core, circle, chain);
        registry.register(item);
        ArmoryRegistry.registerArmorForging(item);
        return item;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void initClient(FMLInitializationEvent event) {
        for (ArcaneArmor item : accessories) {
            ArmoryRegistryClient.addArmorBuilding(ArmorBuildGuiInfo.default3Part(item));
        }
    }

    @SubscribeEvent
    public void registerAccessories(RegistryEvent.Register<AetherAccessory> event) {
        for (ArcaneArmor item : accessories) {
            event.getRegistry().register(new AetherAccessory(item, item.accessoryType));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        IAccessoryInventory inventory = accessories(player);
        if (inventory != null && player.isEntityAlive()) {
            if (!player.world.isRemote) {
                updateWornAccessories(player, inventory);
            }
            boolean changed = false;
            for (ArcaneArmor item : accessories) {
                ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
                if (isActive(stack, item)) {
                    if (!player.world.isRemote) {
                        ItemStack before = stack.copy();
                        item.tickAccessory(player, stack);
                        changed |= !ItemStack.areItemStacksEqual(before, stack) || !isActive(stack, item);
                    } else {
                        item.tickAccessory(player, stack);
                    }
                }
            }
            if (!player.world.isRemote && changed) {
                inventory.markDirty();
                updateWornAccessories(player, inventory);
            }
        } else if (!player.world.isRemote) {
            updateWornAccessories(player, null);
        }
        if (!player.world.isRemote) {
            refreshAttributes(player);
            PlayerState state = getOrCreateState(player);
            if (state.lastDimension != player.dimension) {
                state.lastDimension = player.dimension;
                markManagedAttributesDirty(player);
            }
        }
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        resyncPlayer(event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        resyncPlayer(event.player);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        resyncPlayer(event.player);
    }

    @SubscribeEvent
    public void onPlayerClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        EntityPlayer original = event.getOriginal();
        if (original != null && (original.world == null || !original.world.isRemote)) {
            playerStates.remove(original);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EntityPlayer player = event.player;
        if (player != null && (player.world == null || !player.world.isRemote)) {
            updateWornAccessories(player, null);
            playerStates.remove(player);
        }
    }

    private void resyncPlayer(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        IAccessoryInventory inventory = accessories(player);
        updateWornAccessories(player, player.isEntityAlive() ? inventory : null);
        refreshAttributes(player);
        PlayerState state = getOrCreateState(player);
        state.lastDimension = player.dimension;
        markManagedAttributesDirty(player);
    }

    private PlayerState getOrCreateState(EntityPlayer player) {
        PlayerState state = playerStates.get(player);
        if (state == null) {
            state = new PlayerState(player.dimension);
            playerStates.put(player, state);
        }
        return state;
    }

    private void markManagedAttributesDirty(EntityPlayer player) {
        AbstractAttributeMap map = player.getAttributeMap();
        if (!(map instanceof AttributeMap)) {
            return;
        }
        AttributeMap attributeMap = (AttributeMap) map;
        markAttributeDirty(attributeMap, player.getEntityAttribute(MagicArmor.ARMOR));
        markAttributeDirty(attributeMap, player.getEntityAttribute(MagicArmor.TOUGHNESS));

        PlayerState state = playerStates.get(player);
        if (state == null || state.worn == null) {
            return;
        }
        for (WornAccessory worn : state.worn) {
            if (worn == null || worn.attributeModifiers.isEmpty()) {
                continue;
            }
            for (String attributeName : worn.attributeModifiers.keySet()) {
                markAttributeDirty(attributeMap, attributeMap.getAttributeInstanceByName(attributeName));
            }
        }
    }

    private static void markAttributeDirty(AttributeMap attributeMap, IAttributeInstance instance) {
        if (instance == null || !instance.getAttribute().getShouldWatch()) {
            return;
        }
        if (!instance.getModifiers().isEmpty()
                || Double.compare(instance.getBaseValue(), instance.getAttribute().getDefaultValue()) != 0) {
            attributeMap.onAttributeModified(instance);
        }
    }

    private void updateWornAccessories(EntityPlayer player, IAccessoryInventory inventory) {
        PlayerState state = playerStates.get(player);
        WornAccessory[] previous = state == null ? null : state.worn;
        boolean anyActive = false;
        for (int index = 0; index < accessories.length; index++) {
            ArcaneArmor item = accessories[index];
            ItemStack stack = inventory == null ? ItemStack.EMPTY : inventory.getStackInSlot(item.accessorySlot);
            WornAccessory old = previous == null ? null : previous[index];
            boolean active = isActive(stack, item);
            anyActive |= active;
            if (old == null && !active) {
                continue;
            }
            if (old != null && active && old.stack == stack) {
                List<String> currentTraits = collectTraitIds(stack);
                Multimap<String, AttributeModifier> currentAttributes = collectTraitAttributes(item, stack);
                boolean traitsChanged = !old.traits.equals(currentTraits);
                boolean attributesChanged = !sameModifiers(old.attributeModifiers, currentAttributes);
                boolean missingAppliedAttributes = !attributesChanged && !hasAppliedModifiers(player, currentAttributes);
                if (!traitsChanged && !attributesChanged && !missingAppliedAttributes) {
                    continue;
                }
                previous[index] = new WornAccessory(stack, currentTraits, currentAttributes);
                if (traitsChanged) {
                    for (String id : old.traits) {
                        if (!currentTraits.contains(id)) {
                            ITrait trait = TinkerRegistry.getTrait(id);
                            if (trait instanceof IArmorTrait) {
                                ((IArmorTrait) trait).onArmorRemoved(old.equipped, player, item.armorSlot());
                            }
                        }
                    }
                    for (String id : currentTraits) {
                        if (!old.traits.contains(id)) {
                            ITrait trait = TinkerRegistry.getTrait(id);
                            if (trait instanceof IArmorTrait) {
                                ((IArmorTrait) trait).onArmorEquipped(stack, player, item.armorSlot());
                            }
                        }
                    }
                }
                if (attributesChanged || missingAppliedAttributes) {
                    replaceAttributeModifiers(player, old.attributeModifiers, currentAttributes);
                }
                continue;
            }
            if (state == null) {
                state = new PlayerState(player.dimension);
                playerStates.put(player, state);
            }
            if (previous == null) {
                previous = new WornAccessory[accessories.length];
                state.worn = previous;
            }
            List<String> currentTraits = active ? collectTraitIds(stack) : null;
            Multimap<String, AttributeModifier> currentAttributes = active ? collectTraitAttributes(item, stack) : null;
            previous[index] = active ? new WornAccessory(stack, currentTraits, currentAttributes) : null;
            if (old != null) {
                ItemStack removed = ToolHelper.isBroken(old.stack) || old.stack.isEmpty() ? old.equipped : old.stack;
                forEachArmorTrait(old.traits, trait -> trait.onArmorRemoved(removed, player, item.armorSlot()));
                if (!old.attributeModifiers.isEmpty()) {
                    player.getAttributeMap().removeAttributeModifiers(old.attributeModifiers);
                }
            }
            if (active) {
                forEachArmorTrait(currentTraits, trait -> trait.onArmorEquipped(stack, player, item.armorSlot()));
                if (!currentAttributes.isEmpty()) {
                    player.getAttributeMap().applyAttributeModifiers(currentAttributes);
                }
            }
        }
        if (!anyActive && state != null) {
            state.worn = null;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onPlayerHurt(LivingHurtEvent event) {
        EntityPlayer player = magicHitPlayer(event.getEntityLiving(), event.getSource(), event.getAmount());
        if (player != null) {
            float amount = applyDamageTraits(player, event.getAmount(), event,
                    (trait, stack, damage, current) -> "leveling_armor".equals(trait.getIdentifier())
                            ? current : trait.onHurt(stack, player, event.getSource(), damage, current, event));
            if (!event.isCanceled()) {
                event.setAmount(amount);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onPlayerDamaged(LivingDamageEvent event) {
        EntityPlayer player = magicHitPlayer(event.getEntityLiving(), event.getSource(), event.getAmount());
        if (player != null) {
            float amount = applyDamageTraits(player, event.getAmount(), event,
                    (trait, stack, damage, current) -> trait.onDamaged(stack, player, event.getSource(),
                            damage, current, event));
            if (!event.isCanceled()) {
                event.setAmount(amount);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMagicDamageResolved(LivingDamageEvent event) {
        EntityPlayer player = magicHitPlayer(event.getEntityLiving(), event.getSource(), event.getAmount());
        IAccessoryInventory inventory = player == null ? null : accessories(player);
        if (inventory == null) {
            return;
        }
        boolean changed = false;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (isActive(stack, item) && ReassemblyGroups.isReassemblyArmor(stack)) {
                changed |= ReassemblyGroups.advanceGroup(stack);
            }
        }
        if (changed) {
            inventory.markDirty();
            updateWornAccessories(player, inventory);
        }
    }

    private static EntityPlayer magicHitPlayer(net.minecraft.entity.EntityLivingBase entity, DamageSource source,
            float amount) {
        return entity instanceof EntityPlayer && !entity.world.isRemote && amount > 0
                && MagicArmor.appliesTo(source)
                && !(source instanceof EntityDamageSource && ((EntityDamageSource) source).getIsThornsDamage())
                ? (EntityPlayer) entity : null;
    }

    private float applyDamageTraits(EntityPlayer player, float amount, net.minecraftforge.fml.common.eventhandler.Event event,
            DamageTrait callback) {
        IAccessoryInventory inventory = accessories(player);
        if (inventory == null) {
            return amount;
        }
        updateWornAccessories(player, inventory);
        float current = amount;
        boolean changed = false;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (!isActive(stack, item) || event.isCanceled()) {
                continue;
            }
            NBTTagList tags = TagUtil.getTraitsTagList(stack);
            if (tags.tagCount() == 0) {
                continue;
            }
            ItemStack before = stack.copy();
            for (int index = 0; index < tags.tagCount() && !event.isCanceled(); index++) {
                ITrait trait = TinkerRegistry.getTrait(tags.getStringTagAt(index));
                if (trait instanceof IArmorTrait) {
                    current = callback.apply((IArmorTrait) trait, stack, amount, current);
                }
            }
            changed |= !ItemStack.areItemStacksEqual(before, stack);
        }
        if (changed) {
            inventory.markDirty();
            updateWornAccessories(player, inventory);
        }
        // Antique Armory caps the reduction in each hurt/damage event at 80%.
        return Math.max(current, amount * 0.2F);
    }

    @Override
    public MagicArmor.DefenseChanges modifyDefense(EntityPlayer player, DamageSource source, float damage) {
        IAccessoryInventory inventory = accessories(player);
        if (inventory == null) {
            return null;
        }
        double armor = 0;
        double toughness = 0;
        boolean changed = false;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (!isActive(stack, item)) {
                continue;
            }
            float baseArmor = item.magicArmor(stack);
            float baseToughness = item.magicToughness(stack);
            ArmorModifications modifications = new ArmorModifications(baseArmor, baseToughness);
            NBTTagList tags = TagUtil.getTraitsTagList(stack);
            ItemStack before = tags.tagCount() == 0 ? stack : stack.copy();
            for (int index = 0; index < tags.tagCount(); index++) {
                ITrait trait = TinkerRegistry.getTrait(tags.getStringTagAt(index));
                if (trait instanceof IArmorTrait) {
                    modifications = ((IArmorTrait) trait).getModifications(player, modifications, stack, source,
                            damage, item.armorSlot());
                }
            }
            armor += modifications.armor * modifications.armorMod * modifications.effective - baseArmor;
            toughness += modifications.toughness * modifications.toughnessMod * modifications.effective - baseToughness;
            changed |= !ItemStack.areItemStacksEqual(before, stack);
        }
        if (changed) {
            inventory.markDirty();
            updateWornAccessories(player, inventory);
        }
        return new MagicArmor.DefenseChanges(armor, toughness);
    }

    private static List<String> collectTraitIds(ItemStack stack) {
        NBTTagList tags = TagUtil.getTraitsTagList(stack);
        List<String> ids = new ArrayList<>(tags.tagCount());
        for (int index = 0; index < tags.tagCount(); index++) {
            ids.add(tags.getStringTagAt(index));
        }
        return ids;
    }

    private static void forEachArmorTrait(List<String> traitIds, Consumer<IArmorTrait> action) {
        for (String id : traitIds) {
            ITrait trait = TinkerRegistry.getTrait(id);
            if (trait instanceof IArmorTrait) {
                action.accept((IArmorTrait) trait);
            }
        }
    }

    private static Multimap<String, AttributeModifier> collectTraitAttributes(ArcaneArmor item, ItemStack stack) {
        Multimap<String, AttributeModifier> result = HashMultimap.create();
        NBTTagList tags = TagUtil.getTraitsTagList(stack);
        EntityEquipmentSlot stackSlot = EntityLiving.getSlotForItemStack(stack);
        for (int index = 0; index < tags.tagCount(); index++) {
            ITrait trait = TinkerRegistry.getTrait(tags.getStringTagAt(index));
            if (!(trait instanceof IArmorTrait)) {
                continue;
            }
            Multimap<String, AttributeModifier> raw = HashMultimap.create();
            trait.getAttributeModifiers(stackSlot, stack, raw);
            if (raw.isEmpty() && item.armorType != stackSlot) {
                trait.getAttributeModifiers(item.armorType, stack, raw);
            }
            for (Map.Entry<String, AttributeModifier> entry : raw.entries()) {
                AttributeModifier mod = entry.getValue();
                UUID uniqueId = deriveAccessoryModifierId(item.accessorySlot, entry.getKey(), mod.getID());
                result.put(entry.getKey(), new AttributeModifier(uniqueId, mod.getName(), mod.getAmount(),
                        mod.getOperation()).setSaved(false));
            }
        }
        return result;
    }

    private static UUID deriveAccessoryModifierId(int accessorySlot, String attributeName, UUID originalId) {
        String key = Tags.MOD_ID + ":arcane_accessory:" + accessorySlot + ":" + attributeName + ":" + originalId;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean sameModifiers(Multimap<String, AttributeModifier> first,
            Multimap<String, AttributeModifier> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (Map.Entry<String, AttributeModifier> entry : first.entries()) {
            AttributeModifier left = entry.getValue();
            boolean matched = false;
            for (AttributeModifier right : second.get(entry.getKey())) {
                if (left.getID().equals(right.getID())
                        && left.getOperation() == right.getOperation()
                        && Double.compare(left.getAmount(), right.getAmount()) == 0) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAppliedModifiers(EntityPlayer player, Multimap<String, AttributeModifier> expected) {
        if (expected.isEmpty()) {
            return true;
        }
        AbstractAttributeMap attributeMap = player.getAttributeMap();
        for (Map.Entry<String, AttributeModifier> entry : expected.entries()) {
            IAttributeInstance instance = attributeMap.getAttributeInstanceByName(entry.getKey());
            if (instance == null) {
                continue;
            }
            AttributeModifier wanted = entry.getValue();
            AttributeModifier actual = instance.getModifier(wanted.getID());
            if (actual == null
                    || actual.getOperation() != wanted.getOperation()
                    || Double.compare(actual.getAmount(), wanted.getAmount()) != 0) {
                return false;
            }
        }
        return true;
    }

    private static void replaceAttributeModifiers(EntityPlayer player,
            Multimap<String, AttributeModifier> previous, Multimap<String, AttributeModifier> current) {
        if (!previous.isEmpty()) {
            player.getAttributeMap().removeAttributeModifiers(previous);
        }
        if (!current.isEmpty()) {
            player.getAttributeMap().applyAttributeModifiers(current);
        }
    }

    private interface DamageTrait {
        float apply(IArmorTrait trait, ItemStack stack, float damage, float current);
    }

    private static final class PlayerState {
        WornAccessory[] worn;
        int lastDimension;

        PlayerState(int dimension) {
            this.lastDimension = dimension;
        }
    }

    private static final class WornAccessory {
        final ItemStack stack;
        final ItemStack equipped;
        final List<String> traits;
        final Multimap<String, AttributeModifier> attributeModifiers;

        WornAccessory(ItemStack stack, List<String> traits, Multimap<String, AttributeModifier> attributeModifiers) {
            this.stack = stack;
            this.equipped = stack.copy();
            this.traits = traits;
            this.attributeModifiers = attributeModifiers;
        }
    }

    @Override
    public void refreshAttributes(EntityPlayer player) {
        IAccessoryInventory inventory = accessories(player);
        double armor = 0;
        double toughness = 0;
        if (inventory != null) {
            for (ArcaneArmor item : accessories) {
                ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
                if (isActive(stack, item)) {
                    armor += item.magicArmor(stack);
                    toughness += item.magicToughness(stack);
                }
            }
        }
        updateModifier(player, MagicArmor.ARMOR, armor);
        updateModifier(player, MagicArmor.TOUGHNESS, toughness);
    }

    @Override
    public void damageEquipment(EntityPlayer player, DamageSource source, float incomingDamage) {
        IAccessoryInventory inventory = accessories(player);
        if (inventory == null) {
            return;
        }
        int wearDamage = Math.max(1, (int) incomingDamage);
        boolean levelingLoaded = Loader.isModLoaded("tinkertoolleveling");
        boolean changed = false;
        for (ArcaneArmor item : accessories) {
            ItemStack stack = inventory.getStackInSlot(item.accessorySlot);
            if (!isActive(stack, item)) {
                continue;
            }
            ItemStack before = stack.copy();
            if (levelingLoaded) {
                ArcaneArmorLeveling.awardXp(stack, player, incomingDamage);
            }
            if (item.magicArmor(stack) > 0 || item.magicToughness(stack) > 0) {
                item.wear(player, stack, source, wearDamage);
            }
            changed |= !ItemStack.areItemStacksEqual(before, stack);
        }
        if (changed) {
            inventory.markDirty();
            updateWornAccessories(player, inventory);
            refreshAttributes(player);
        }
    }

    private static IAccessoryInventory accessories(EntityPlayer player) {
        IPlayerAether aetherPlayer = AetherAPI.getInstance().get(player);
        return aetherPlayer == null ? null : aetherPlayer.getAccessoryInventory();
    }

    private static boolean isActive(ItemStack stack, ArcaneArmor item) {
        return stack.getItem() == item && stack.hasTagCompound() && !ToolHelper.isBroken(stack);
    }

    private static void updateModifier(EntityPlayer player, IAttribute attribute, double value) {
        IAttributeInstance instance = player.getEntityAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(EQUIPMENT_MODIFIER);
        if (current != null) {
            if (current.getAmount() == value) {
                return;
            }
            instance.removeModifier(current);
        }
        if (value != 0) {
            instance.applyModifier(new AttributeModifier(EQUIPMENT_MODIFIER, "Aether arcane armor", value, 0)
                    .setSaved(false));
        }
    }
}
