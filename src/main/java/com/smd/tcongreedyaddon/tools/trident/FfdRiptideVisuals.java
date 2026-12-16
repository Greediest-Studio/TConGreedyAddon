package com.smd.tcongreedyaddon.tools.trident;

import com.smd.tcongreedyaddon.TConGreedyAddon;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Method;

final class FfdRiptideVisuals {
    private static final Method SEND_STATE = findSender();

    private FfdRiptideVisuals() {}

    static void sync(EntityPlayer player, int ticks) {
        if (SEND_STATE == null || !(player instanceof EntityPlayerMP)) {
            return;
        }
        try {
            // Send FFD's visual packet without starting its separate server-side attack logic.
            SEND_STATE.invoke(null, player, ticks);
        } catch (ReflectiveOperationException e) {
            TConGreedyAddon.LOGGER.warn("Could not send Farmer's Future Delight riptide animation", e);
        }
    }

    private static Method findSender() {
        if (!Loader.isModLoaded("farmers_future_delight")) {
            return null;
        }
        try {
            return Class.forName("xy177.farmersfuturedelight.common.network.FFDNetwork")
                    .getMethod("sendRiptideState", EntityPlayerMP.class, int.class);
        } catch (ReflectiveOperationException e) {
            TConGreedyAddon.LOGGER.warn("Could not find Farmer's Future Delight's riptide animation packet", e);
            return null;
        }
    }
}
