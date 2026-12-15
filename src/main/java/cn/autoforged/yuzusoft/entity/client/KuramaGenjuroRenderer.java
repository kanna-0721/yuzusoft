package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.KuramaGenjuroEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 鞍马玄十郎渲染器：复用原版 Alex 细臂人形模型（64×64 皮肤布局）。 */
public class KuramaGenjuroRenderer
        extends MobRenderer<KuramaGenjuroEntity, HumanoidModel<KuramaGenjuroEntity>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/kurama_genjuro.png");

    public KuramaGenjuroRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(KuramaGenjuroEntity entity) {
        return TEXTURE;
    }
}
