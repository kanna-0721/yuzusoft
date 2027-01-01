package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.ChazonoNayukaEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 茶园那优花渲染器：复用原版细臂（Alex）玩家模型层。
 * 贴图文件缺省时只会显示紫黑格，不影响运行。
 */
public class ChazonoNayukaRenderer
        extends HumanoidMobRenderer<ChazonoNayukaEntity, HumanoidModel<ChazonoNayukaEntity>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/chazono_nayuka.png");

    public ChazonoNayukaRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ChazonoNayukaEntity entity) {
        return TEXTURE;
    }
}
