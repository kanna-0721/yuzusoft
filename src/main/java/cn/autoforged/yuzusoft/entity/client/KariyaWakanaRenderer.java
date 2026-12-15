package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 和奏/黑奏渲染器：复用原版细臂（Alex）玩家模型层，按夜间形态切换贴图。
 * 贴图文件缺省时只会显示紫黑格，不影响运行。
 */
public class KariyaWakanaRenderer extends HumanoidMobRenderer<KariyaWakanaEntity, HumanoidModel<KariyaWakanaEntity>> {

    private static final ResourceLocation NORMAL = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/kariya_wakana.png");
    private static final ResourceLocation NIGHT = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/kariya_kurokana.png");

    public KariyaWakanaRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(KariyaWakanaEntity entity) {
        return entity.isNightForm() ? NIGHT : NORMAL;
    }
}
