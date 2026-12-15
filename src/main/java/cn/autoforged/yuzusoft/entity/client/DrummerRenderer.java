package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.DrummerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 鼓手渲染器（并入自 toxic_drummer 工程）：Alex 细手臂人形模型（slim=true）。
 * HumanoidMobRenderer 自带 ItemInHandLayer，手上的鼓自动渲染。
 */
public class DrummerRenderer extends HumanoidMobRenderer<DrummerEntity, PlayerModel<DrummerEntity>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "drummer"), "main");

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/drummer.png");

    public DrummerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), true), 0.5F);
    }

    /** Alex 细手臂模型网格（64x64 图集）。 */
    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64);
    }

    @Override
    public void render(DrummerEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        PlayerModel<DrummerEntity> model = this.getModel();
        model.rightArmPose = entity.getMainHandItem().isEmpty()
            ? HumanoidModel.ArmPose.EMPTY
            : HumanoidModel.ArmPose.ITEM;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DrummerEntity entity) {
        return TEXTURE;
    }
}
