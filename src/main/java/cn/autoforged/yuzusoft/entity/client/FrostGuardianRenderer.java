package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.FrostGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;

public class FrostGuardianRenderer extends LivingEntityRenderer<FrostGuardianEntity,FrostGuardianModel<FrostGuardianEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/frost_guardian.png");

    public FrostGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new FrostGuardianModel<>(context.bakeLayer(FrostGuardianModel.LAYER_LOCATION)), 1.0F);
        // 融合体：把 HEAD 槽里的头颅物品画在头上
        this.addLayer(new AgeScaledHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(FrostGuardianEntity entity) {
        return TEXTURE;
    }
    @Override
    protected boolean shouldShowName(FrostGuardianEntity entity) {
        return false;
    }

    @Override
    protected void scale(FrostGuardianEntity entity, PoseStack poseStack, float partialTick) {
        super.scale(entity, poseStack, partialTick);
        if (entity.isBaby()) {
            poseStack.scale(0.5F, 0.5F, 0.5F);
        }
        // 坐下时模型把双腿折成水平，最低点抬到腿底面（离地 0.625 格）；这里整体下移相同距离让坐姿贴地。
        // 此处坐标系已被 scale(-1,-1,1) 翻转（+Y 指向下方），正数即为向下；缩放后位移会随幼年缩放同比例。
        // 骑乘时不做补偿，落座高度交给 EntityType 的 ridingOffset(-0.6F)。
        if (entity.isInSittingPose() && !entity.isPassenger()) {
            poseStack.translate(0.0F, 0.625F, 0.0F);
        }
    }
}
