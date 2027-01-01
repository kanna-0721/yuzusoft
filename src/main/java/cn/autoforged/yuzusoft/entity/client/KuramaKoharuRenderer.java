package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.KuramaKoharuEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * 鞍马小春渲染器：Alex 细臂人形模型，贴图 {@code textures/entity/kurama_koharu.png}。
 */
public class KuramaKoharuRenderer extends MobRenderer<KuramaKoharuEntity, KuramaKoharuModel> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "kurama_koharu"), "main");

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/kurama_koharu.png");

    public KuramaKoharuRenderer(EntityRendererProvider.Context context) {
        super(context, new KuramaKoharuModel(context.bakeLayer(LAYER)), 0.5F);
        // MobRenderer 不自带 CustomHeadLayer：不补的话融合体/戴头颅时身体头被隐藏、头颅没人画（看不到头）。
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(KuramaKoharuEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(KuramaKoharuEntity entity, PoseStack poseStack, float partialTick) {
        // 坐姿时双腿折成水平，模型最低点抬高 0.625 格，这里整体下移贴地。
        if (entity.isInSittingPose() && !entity.isPassenger()) {
            poseStack.translate(0.0F, 0.625F, 0.0F);
        }
    }
}
