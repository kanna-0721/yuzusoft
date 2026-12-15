package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WitherBossRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 凋绫渲染器：整体复用原版 {@link WitherBossRenderer}（模型、2 倍缩放、自发光、护甲图层都不变），
 * 只把贴图换成 {@code diaoling.png}（三个头是丛雨的头、身体浅绿）与不死期的
 * {@code diaoling_invulnerable.png}。
 */
@OnlyIn(Dist.CLIENT)
public class DiaoLingRenderer extends WitherBossRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/diaoling.png");
    private static final ResourceLocation TEXTURE_INVULNERABLE = ResourceLocation.fromNamespaceAndPath(
            CycloneSwordMod.MODID, "textures/entity/diaoling_invulnerable.png");

    public DiaoLingRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(WitherBoss entity) {
        int invulnerableTicks = entity.getInvulnerableTicks();
        return invulnerableTicks > 0 && (invulnerableTicks > 80 || invulnerableTicks / 5 % 2 != 1)
                ? TEXTURE_INVULNERABLE
                : TEXTURE;
    }
}
