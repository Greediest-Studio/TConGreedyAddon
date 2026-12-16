package com.smd.tcongreedyaddon.mixin.conarm;

import c4.conarm.common.events.ArmorEvents;
import c4.conarm.lib.capabilities.ArmorAbilityHandler;
import c4.conarm.lib.capabilities.ArmorAbilityHandler.IArmorAbilities;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.smd.tcongreedyaddon.plugin.conarm.ConArmModule;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Map;

@Mixin(value = ArmorEvents.class, remap = false)
abstract class MixinArmorAbilityTick {
    @WrapMethod(method = "onPlayerTick", require = 1)
    private void tcongreedyaddon$tickAccessoryAbilities(TickEvent.PlayerTickEvent event, Operation<Void> original) {
        IArmorAbilities abilities = event.phase == TickEvent.Phase.END
                ? ArmorAbilityHandler.getArmorAbilitiesData(event.player) : null;
        if (abilities == null) {
            original.call(event);
            return;
        }

        Map<String, Integer> armorAbilities = abilities.getAbilityMap();
        Map<String, Integer> combined = ConArmModule.getTickAbilities(event.player, armorAbilities);
        if (combined == armorAbilities) {
            original.call(event);
            return;
        }

        // Some callbacks read their level from the capability during the tick.
        abilities.setAbilityMap(combined);
        ConArmModule.setAbilityTickActive(true);
        try {
            original.call(event);
        } finally {
            ConArmModule.setAbilityTickActive(false);
            abilities.setAbilityMap(armorAbilities);
        }
    }
}
