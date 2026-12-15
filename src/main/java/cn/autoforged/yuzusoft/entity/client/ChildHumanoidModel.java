package cn.autoforged.yuzusoft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/**
 * 幼年人形模型：渲染时忽略 {@code young} 标记，不使用原版对幼年模型的头/身体分别缩放。
 * <p>
 * 原版 {@code HumanoidModel} 继承 {@code AgeableListModel}，幼年时会把头缩到 0.75、身体缩到 0.5，
 * 导致整体偏小，并且帽子层（hat）会被缩到头部方块内部而看不见。这里改为统一比例渲染，
 * 与天音（{@code HumanoidCreatureModel}）的幼年表现一致：整体只靠渲染器缩放。
 */
public class ChildHumanoidModel<T extends LivingEntity> extends PlayerModel<T> {

    public ChildHumanoidModel(ModelPart root) {
        super(root, true);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               int color) {
        this.headParts().forEach(part -> part.render(poseStack, buffer, packedLight, packedOverlay, color));
        this.bodyParts().forEach(part -> part.render(poseStack, buffer, packedLight, packedOverlay, color));
    }
}
