package com.smd.tcongreedyaddon.mixin.tconstruct;

import io.netty.buffer.ByteBuf;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.tools.common.network.ToolStationSelectionPacket;

@Mixin(value = ToolStationSelectionPacket.class, remap = false)
public abstract class MixinToolStationSelectionPacket {
    @Shadow public ToolCore tool;
    @Shadow public int activeSlots;

    @Inject(method = "toBytes", at = @At("HEAD"), cancellable = true)
    private void tcongreedyaddon$writeExtendedToolId(ByteBuf buf, CallbackInfo ci) {
        if (tool == null) {
            return;
        }
        int id = Item.getIdFromItem(tool);
        if (id > Short.MAX_VALUE) {
            // Preserve the original header and append the full ID for extended registries.
            buf.writeShort(-1);
            buf.writeInt(activeSlots);
            buf.writeInt(id);
            ci.cancel();
        }
    }

    @Inject(method = "fromBytes", at = @At("RETURN"))
    private void tcongreedyaddon$readExtendedToolId(ByteBuf buf, CallbackInfo ci) {
        if (tool == null && buf.readableBytes() == Integer.BYTES) {
            Item item = Item.getItemById(buf.readInt());
            if (item instanceof ToolCore) {
                tool = (ToolCore) item;
            }
        }
    }
}
