package com.smd.tcongreedyaddon.proxy;

import com.smd.tcongreedyaddon.Tags;
import com.smd.tcongreedyaddon.client.CombatTraitClient;
import com.smd.tcongreedyaddon.client.FrostFreezeClient;
import com.smd.tcongreedyaddon.client.render.material.EdgeMulticolourMaterialRenderInfo;
import com.smd.tcongreedyaddon.init.BookTransformerAppendModifiers;
import com.smd.tcongreedyaddon.init.BookTransformerAppendTrident;
import com.smd.tcongreedyaddon.tools.trident.TridentClient;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.MinecraftForge;
import slimeknights.mantle.client.book.repository.BookRepository;
import slimeknights.mantle.client.book.repository.FileRepository;
import slimeknights.tconstruct.common.ModelRegisterUtil;
import slimeknights.tconstruct.library.book.TinkerBook;
import slimeknights.tconstruct.library.client.material.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.tools.IToolPart;
import slimeknights.tconstruct.library.tools.ToolCore;

import java.util.List;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerCombatTraitClient() {
        MinecraftForge.EVENT_BUS.register(new CombatTraitClient());
        MinecraftForge.EVENT_BUS.register(new FrostFreezeClient());
    }

    @Override
    public void receiveReassemblyPool(long ticket, List<String> ids) {
        CombatTraitClient.receivePool(ticket, ids);
    }

    @Override
    public void receiveThermalArc(int dimension, double x, double y, double z) {
        CombatTraitClient.receiveArc(dimension, x, y, z);
    }

    @Override
    public void receiveFrostArc(int dimension, int caster, Vec3d start, Vec3d end, Vec3d forward) {
        FrostFreezeClient.receiveArc(dimension, caster, start, end, forward);
    }

    @Override
    public void receiveFrostSwing() {
        FrostFreezeClient.swingMainHand();
    }

    @Override
    public void receiveTridentRiptide(int dimension, int entityId, EnumHand hand) {
        TridentClient.receiveRiptide(dimension, entityId, hand);
    }

    public static final BookRepository TCON_BOOK_REPO = new FileRepository("tconstruct:book");

    @Override
    public void registerMaterialRenderers() {
        MaterialRenderInfoLoader.addRenderInfo(
                Tags.MOD_ID + ".edge_muticolour", EdgeMulticolourMaterialRenderInfo.Deserializer.class);
    }

    @Override
    public void registerToolModel(ToolCore tc) {
        ModelRegisterUtil.registerToolModel(tc);
    }

    @Override
    public void registerBookData() {
        TinkerBook.INSTANCE.addTransformer(new BookTransformerAppendModifiers());
        TinkerBook.INSTANCE.addTransformer(new BookTransformerAppendTrident());
    }

    @Override
    public <T extends Item & IToolPart> void registerToolPartModel(T part) {
        ModelRegisterUtil.registerPartModel(part);
    }
}
