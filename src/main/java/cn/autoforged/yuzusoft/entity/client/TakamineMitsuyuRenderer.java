package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.TakamineMitsuyuEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * 高岭充优：幼年形态，做法与天音/七海/希等宠物一致 ——
 * 使用完整的 PlayerModel（含帽子/外套/袖子/裤子外层），由 {@link ChildHumanoidModel}
 * 统一比例渲染（不套用原版幼年变形），最后整体缩放到 0.6。
 * 贴图直接复用栞那的成年贴图，保留其原本的发型与发饰。
 */
public class TakamineMitsuyuRenderer
        extends HumanoidMobRenderer<TakamineMitsuyuEntity, ChildHumanoidModel<TakamineMitsuyuEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/sprinkler_creep.png");

    public TakamineMitsuyuRenderer(EntityRendererProvider.Context context) {
        super(context, new ChildHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.3F);
        // 永远幼年（isBaby()==true）但不走原版幼年缩放：换掉原版 CustomHeadLayer（它会把头颅往下挪到躯干中间）
        this.layers.removeIf(layer -> layer instanceof CustomHeadLayer);
        this.addLayer(new ChildHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TakamineMitsuyuEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(TakamineMitsuyuEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.6F, 0.6F, 0.6F);
    }
}
