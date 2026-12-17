package com.smd.tcongreedyaddon.proxy;

import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import java.util.List;
import slimeknights.tconstruct.library.tools.IToolPart;
import slimeknights.tconstruct.library.tools.ToolCore;

public class CommonProxy {

    public void registerCombatTraitClient() {}

    public void receiveReassemblyPool(long ticket, List<String> ids) {}

    public void receiveThermalArc(int dimension, double x, double y, double z) {}
    public void receiveTridentRiptide(int dimension, int entityId, EnumHand hand) {}

    public void registerMaterialRenderers() {
    }

    public void registerToolModel(ToolCore tc) {
    }

    public <T extends Item & IToolPart> void registerToolPartModel(T part) {
    }

    public void registerBookData() {
    }
}
