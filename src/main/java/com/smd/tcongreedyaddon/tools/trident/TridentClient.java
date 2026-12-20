package com.smd.tcongreedyaddon.tools.trident;

import com.smd.tcongreedyaddon.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.commons.lang3.tuple.Pair;
import slimeknights.tconstruct.library.utils.TagUtil;

import javax.vecmath.Matrix4f;
import java.util.Collections;

public final class TridentClient {
    private static final ModelResourceLocation FLAT = model("tools/trident.tcon");
    private static final ModelResourceLocation HELD = model("trident_in_hand");
    private static final ModelResourceLocation THROWING = model("trident_throwing");
    private static EntityPlayer riptidePlayer;
    private static World riptideWorld;
    private static EnumHand riptideHand;

    private TridentClient() {}

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(ThrownTrident.class, ThrownTridentRenderer::new);
        MinecraftForge.EVENT_BUS.register(TridentClient.class);
    }

    public static void receiveRiptide(int dimension, int entityId, EnumHand hand) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.player == null || mc.world == null || mc.player.getEntityId() != entityId
                    || mc.world.provider.getDimension() != dimension) {
                return;
            }
            riptidePlayer = hand == null ? null : mc.player;
            riptideWorld = hand == null ? null : mc.world;
            riptideHand = hand;
        });
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == riptideWorld) {
            riptidePlayer = null;
            riptideWorld = null;
            riptideHand = null;
        }
    }

    public static void registerItemModels(TinkerTrident item) {
        ModelLoader.registerItemVariants(item, HELD, THROWING);
        item.setTileEntityItemStackRenderer(new TileEntityItemStackRenderer() {
            private final ThrownTridentRenderer.TridentModel model = new ThrownTridentRenderer.TridentModel();

            @Override
            public void renderByItem(ItemStack stack, float partialTicks) {
                Minecraft.getMinecraft().getTextureManager().bindTexture(ThrownTridentRenderer.TEXTURE);
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.scale(1F, -1F, -1F);
                    model.render(TagUtil.getBaseMaterialsTagList(stack));
                } finally {
                    GlStateManager.color(1F, 1F, 1F, 1F);
                    GlStateManager.popMatrix();
                }
            }
        });
    }

    private static ModelResourceLocation model(String path) {
        return new ModelResourceLocation(Tags.MOD_ID + ":" + path, "inventory");
    }

    @SubscribeEvent
    public static void registerTextures(TextureStitchEvent.Pre event) {
        if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            event.getMap().registerSprite(ThrownTridentRenderer.CHROMASTEEL_TEXTURE);
        }
    }

    @SubscribeEvent
    public static void bake(ModelBakeEvent event) {
        IBakedModel flat = event.getModelRegistry().getObject(FLAT);
        IBakedModel held = event.getModelRegistry().getObject(HELD);
        IBakedModel throwing = event.getModelRegistry().getObject(THROWING);
        if (flat == null || held == null || throwing == null
                || !held.isBuiltInRenderer() || !throwing.isBuiltInRenderer()) {
            return;
        }
        event.getModelRegistry().putObject(FLAT, new BakedModelWrapper<IBakedModel>(flat) {
            private final ItemOverrideList overrides = new ItemOverrideList(Collections.emptyList()) {
                @Override
                public IBakedModel handleItemState(IBakedModel model, ItemStack stack, World world,
                        EntityLivingBase entity) {
                    IBakedModel icon = flat.getOverrides().handleItemState(flat, stack, world, entity);
                    boolean charging = entity != null && entity.isHandActive() && entity.getActiveItemStack() == stack;
                    return new HeldModel(icon, charging ? throwing : held);
                }
            };

            @Override
            public ItemOverrideList getOverrides() {
                return overrides;
            }
        });
    }

    private static final class HeldModel extends BakedModelWrapper<IBakedModel> {
        private final IBakedModel held;

        HeldModel(IBakedModel flat, IBakedModel held) {
            super(flat);
            this.held = held;
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType transform) {
            switch (transform) {
                case FIRST_PERSON_LEFT_HAND:
                case FIRST_PERSON_RIGHT_HAND:
                case THIRD_PERSON_LEFT_HAND:
                case THIRD_PERSON_RIGHT_HAND:
                    return held.handlePerspective(transform);
                default:
                    return super.handlePerspective(transform);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void chargePose(RenderSpecificHandEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(event.getItemStack().getItem() instanceof TinkerTrident) || mc.player == null) {
            return;
        }
        boolean dashing = riptidePlayer == mc.player && riptideWorld == mc.world && riptideHand == event.getHand();
        if (!dashing && (Loader.isModLoaded("farmers_future_delight")
                || !mc.player.isHandActive() || mc.player.getActiveHand() != event.getHand())) {
            return;
        }
        EnumHandSide side = event.getHand() == EnumHand.MAIN_HAND
                ? mc.player.getPrimaryHand() : mc.player.getPrimaryHand().opposite();
        boolean right = side == EnumHandSide.RIGHT;
        int direction = right ? 1 : -1;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(direction * 0.15F, 0.18F - 0.6F * event.getEquipProgress(), -0.62F);
            if (dashing) {
                GlStateManager.rotate(direction * 65, 0, 1, 0);
                GlStateManager.rotate(direction * -85, 0, 0, 1);
            } else {
                float charge = Math.max(0, Math.min(1, (event.getItemStack().getMaxItemUseDuration()
                        - mc.player.getItemInUseCount() + event.getPartialTicks()) / 10F));
                GlStateManager.rotate(-55, 1, 0, 0);
                GlStateManager.rotate(direction * 35, 0, 1, 0);
                GlStateManager.translate(0, 0, charge * 0.2F);
            }
            mc.getItemRenderer().renderItemSide(mc.player, event.getItemStack(), right
                    ? TransformType.FIRST_PERSON_RIGHT_HAND : TransformType.FIRST_PERSON_LEFT_HAND, !right);
        } finally {
            GlStateManager.popMatrix();
        }
        event.setCanceled(true);
    }
}
