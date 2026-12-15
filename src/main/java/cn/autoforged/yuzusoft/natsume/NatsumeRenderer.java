package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class NatsumeRenderer extends HumanoidMobRenderer<NatsumeEntity, HumanoidModel<NatsumeEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/natsume.png");
    private static final ResourceLocation TEXTURE_BARISTA = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/natsume_barista.png");
    private static final ResourceLocation TEXTURE_BAKER = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "textures/entity/natsume_baker.png");

    public NatsumeRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
        // 复用玩家动画层，让模型与玩家皮肤协调
        this.addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(
            this,
            new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(NatsumeEntity entity) {
        int role = entity.getCafeRole();
        if (role == NatsumeEntity.BARISTA) return TEXTURE_BARISTA;
        if (role == NatsumeEntity.BAKER) return TEXTURE_BAKER;
        return TEXTURE;
    }
}
