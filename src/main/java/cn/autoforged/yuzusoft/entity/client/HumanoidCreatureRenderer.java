package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.HumanoidCreatureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;

public class HumanoidCreatureRenderer extends MobRenderer<HumanoidCreatureEntity, HumanoidCreatureModel<HumanoidCreatureEntity>> {

    public HumanoidCreatureRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidCreatureModel<>(context.bakeLayer(HumanoidCreatureModel.LAYER_LOCATION)), 0.5F);
        // 融合体：把 HEAD 槽里的头颅物品画在头上（MobRenderer 不自带该层）
        this.addLayer(new AgeScaledHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        // MobRenderer 不像 HumanoidMobRenderer 自带手持物品层，这里手动补上。
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(HumanoidCreatureEntity entity) {
        boolean isSitting = entity.isOrderedToSit() || (entity.getVehicle() instanceof Boat);
        if (isSitting) {
            return ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/humanoid_creature_sit.png");
        } else {
            return ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/humanoid_creature.png");
        }
    }

    @Override
    protected void scale(HumanoidCreatureEntity entity, PoseStack poseStack, float partialTick) {
        float scale = entity.isBaby() ? 0.6F : 1.0F;
        poseStack.scale(scale, scale, scale);
        // 坐下时模型把双腿折成水平，最低点抬到腿底面（离地 0.625 格）；这里整体下移相同距离让坐姿贴地。
        // 此处坐标系已被 scale(-1,-1,1) 翻转（+Y 指向下方），正数即为向下，且位移会随幼年缩放同比例。
        // 乘船（isPassenger）时不做补偿，落座高度交给船。
        if (entity.isInSittingPose() && !entity.isPassenger()) {
            poseStack.translate(0.0F, 0.625F, 0.0F);
        }
    }
}