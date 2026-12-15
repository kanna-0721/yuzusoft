package cn.autoforged.yuzusoft.elina;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ElinaClient {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/elina.png");

    private ElinaClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ElinaRegistry.ELINA.get(), ElinaRenderer::new);
    }

    // 使用原版细臂 Alex 玩家模型层（PLAYER_SLIM）渲染，无需自定义模型
    private static final class ElinaRenderer extends HumanoidMobRenderer<ElinaEntity, HumanoidModel<ElinaEntity>> {
        private ElinaRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.35F);
        }

        @Override
        public ResourceLocation getTextureLocation(ElinaEntity entity) {
            return TEXTURE;
        }
    }
}
