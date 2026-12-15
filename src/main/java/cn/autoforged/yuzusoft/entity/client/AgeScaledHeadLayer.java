package cn.autoforged.yuzusoft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;

/**
 * 供「幼年缩小写在渲染器 scale() 里」的实体使用的头颅层。
 * <p>
 * 原版 {@link CustomHeadLayer} 的幼年补偿（{@code translate(0, 0.03125, 0); scale(0.7); translate(0, 1, 0);}）
 * 是按 {@code AgeableListModel} 的约定设计的：幼年缩放在模型内部的 {@code renderToBuffer} 里完成，
 * RenderLayer 拿到的仍是成年坐标（头枢轴约 1.5 格），因此需要额外把头颅下移约 0.7 格。
 * <p>
 * 七海/霜守/小希等模型是 {@code HierarchicalModel}，幼年缩小在渲染器 {@code scale()} 里，
 * 会同时作用于 RenderLayer。此时再走原版补偿，头颅会被额外下移约 {@code 0.7 × 幼年缩放} 格，
 * 视觉上落到胸口/身体中间。这里在委托前把这段竖直位移抵消掉，只保留 0.7 的缩放。
 */
public class AgeScaledHeadLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends CustomHeadLayer<T, M> {

    /** 原版幼年补偿的竖直位移：0.03125 + 1.0 × 0.7。 */
    private static final float VANILLA_BABY_Y_OFFSET = 0.03125F + 1.0F * 0.7F;

    public AgeScaledHeadLayer(RenderLayerParent<T, M> renderer, EntityModelSet modelSet, ItemInHandRenderer itemInHandRenderer) {
        super(renderer, modelSet, itemInHandRenderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T livingEntity,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (livingEntity.isBaby() && !(livingEntity instanceof Villager)) {
            poseStack.pushPose();
            poseStack.translate(0.0F, -VANILLA_BABY_Y_OFFSET, 0.0F);
            super.render(poseStack, bufferSource, packedLight, livingEntity, limbSwing, limbSwingAmount,
                    partialTicks, ageInTicks, netHeadYaw, headPitch);
            poseStack.popPose();
        } else {
            super.render(poseStack, bufferSource, packedLight, livingEntity, limbSwing, limbSwingAmount,
                    partialTicks, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
