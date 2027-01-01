package cn.autoforged.yuzusoft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.SkullBlock;

import java.util.Map;

/**
 * 「没有套用原版幼年缩放」的幼年人形（{@link ChildHumanoidModel}）专用头部层。
 * <p>
 * 原版 {@link CustomHeadLayer} 对所有 {@code isBaby()} 为真的生物都会先
 * {@code translate(0, 1, 0) + scale(0.7)} 把头颅往下挪 1 格、缩到 0.7 倍，用来对齐原版幼年模型的头；
 * 但高岭充优 / 朝武和人永远是幼年（{@code isBaby() == true}）却故意不走原版幼年缩放，
 * 而是用渲染器整体 0.6 缩放——结果头颅被挪到躯干中间、还变小了。
 * 这里照搬原版逻辑，只去掉幼年修正，让头颅正好套在模型头部上。
 */
public class ChildHeadLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends RenderLayer<T, M> {
    private final Map<SkullBlock.Type, SkullModelBase> skullModels;
    private final ItemInHandRenderer itemInHandRenderer;

    public ChildHeadLayer(RenderLayerParent<T, M> renderer, EntityModelSet modelSet,
                          ItemInHandRenderer itemInHandRenderer) {
        super(renderer);
        this.skullModels = SkullBlockRenderer.createSkullRenderers(modelSet);
        this.itemInHandRenderer = itemInHandRenderer;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T livingEntity,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack itemstack = livingEntity.getItemBySlot(EquipmentSlot.HEAD);
        if (itemstack.isEmpty()) {
            return;
        }
        Item item = itemstack.getItem();
        poseStack.pushPose();
        // 与 CustomHeadLayer 一致：先套用模型头部的姿态（转头 / 低头）
        this.getParentModel().getHead().translateAndRotate(poseStack);
        if (item instanceof BlockItem blockItem && blockItem.getBlock() instanceof AbstractSkullBlock skullBlock) {
            poseStack.scale(1.1875F, -1.1875F, -1.1875F);
            ResolvableProfile profile = itemstack.get(DataComponents.PROFILE);
            poseStack.translate(-0.5D, 0.0D, -0.5D);
            SkullBlock.Type type = skullBlock.getType();
            SkullModelBase skullModel = this.skullModels.get(type);
            RenderType renderType = SkullBlockRenderer.getRenderType(type, profile);
            float anim = livingEntity.walkAnimation.position(partialTicks);
            SkullBlockRenderer.renderSkull(null, 180.0F, anim, poseStack, buffer, packedLight, skullModel, renderType);
        } else if (!(item instanceof ArmorItem armor) || armor.getEquipmentSlot() != EquipmentSlot.HEAD) {
            CustomHeadLayer.translateToHead(poseStack, false);
            this.itemInHandRenderer.renderItem(livingEntity, itemstack, ItemDisplayContext.HEAD, false,
                    poseStack, buffer, packedLight);
        }
        poseStack.popPose();
    }
}
