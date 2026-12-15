package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.XiaoxiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public final class XiaoxiRenderer extends MobRenderer<XiaoxiEntity, XiaoxiModel> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "xiaoxi"), "main");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/xiaoxi.png");

    public XiaoxiRenderer(EntityRendererProvider.Context context) {
        super(context, new XiaoxiModel(context.bakeLayer(LAYER)), 0.5F);
        // 融合体：把 HEAD 槽里的头颅物品画在头上（MobRenderer 不自带该层）
        this.addLayer(new AgeScaledHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        // MobRenderer 不像 HumanoidMobRenderer 自带手持物品层，这里手动补上（PlayerModel 已实现 ArmedModel）。
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(XiaoxiEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(XiaoxiEntity entity, PoseStack poseStack, float partialTickTime) {
        // 幼年整体缩小（模型与 hat/jacket/sleeve/pants 等所有 layer 一起缩放），
        // 碰撞箱与影子由 getAgeScale() 同步缩小。放大部分为 1.0，对成年无影响。
        float scale = entity.getAgeScale();
        poseStack.scale(scale, scale, scale);

        // 被命令坐下时 animateSitting 把双腿折成水平：腿绕髋部枢轴旋转后，模型最低点从脚底（模型 Y=24）
        // 抬到腿底平面（模型 Y=14，即离地 0.625 格）；这里把模型整体下移相同距离，让坐姿正好落在地面上。
        // 注意：此处坐标系已被 scale(-1,-1,1) 翻转（+Y 指向下方），所以正数即为向下；数量会随幼年缩放同比例。
        // 骑乘时不做补偿，落座高度交给 EntityType 的 ridingOffset(-0.6F)。
        if (entity.isInSittingPose() && !entity.isPassenger()) {
            poseStack.translate(0.0F, 0.625F, 0.0F);
        }
    }
}
