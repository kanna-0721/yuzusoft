package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.HoshikawaKaguyaEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/** 星河辉耶渲染器：复用原版 Alex 细臂人形模型（64×64 皮肤布局）。 */
public class HoshikawaKaguyaRenderer
        extends MobRenderer<HoshikawaKaguyaEntity, HumanoidModel<HoshikawaKaguyaEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/hoshikawa_kaguya.png");

    public HoshikawaKaguyaRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
        // MobRenderer 不自带 CustomHeadLayer：不补的话融合体/戴头颅时身体头被隐藏、头颅没人画（看不到头）。
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(HoshikawaKaguyaEntity entity) {
        return TEXTURE;
    }
}
