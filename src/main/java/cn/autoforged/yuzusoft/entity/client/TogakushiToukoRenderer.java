package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.TogakushiToukoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * 户隐憧子的渲染器：Alex 细臂（slim）人形模型，
 * 贴图为 {@code textures/entity/togakushi_touko.png}（64x64 细臂皮肤布局）。
 */
public class TogakushiToukoRenderer extends MobRenderer<TogakushiToukoEntity, TogakushiToukoModel> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "togakushi_touko"), "main");

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/togakushi_touko.png");

    public TogakushiToukoRenderer(EntityRendererProvider.Context context) {
        super(context, new TogakushiToukoModel(context.bakeLayer(LAYER)), 0.5F);
        // MobRenderer 不自带 CustomHeadLayer：不补的话融合体/戴头颅时身体头被隐藏、头颅没人画（看不到头）。
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        // MobRenderer 不自带手持物品层，手动补上（PlayerModel 已实现 ArmedModel）。
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(TogakushiToukoEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(TogakushiToukoEntity entity, PoseStack poseStack, float partialTick) {
        float scale = entity.isBaby() ? 0.6F : 1.0F;
        poseStack.scale(scale, scale, scale);
        // 坐姿时双腿折成水平，模型最低点抬高 0.625 格，这里整体下移贴地（与其它人形生物一致）。
        if (entity.isInSittingPose() && !entity.isPassenger()) {
            poseStack.translate(0.0F, 0.625F, 0.0F);
        }
    }
}
