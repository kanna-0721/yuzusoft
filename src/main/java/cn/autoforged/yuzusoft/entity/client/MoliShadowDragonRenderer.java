package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.entity.custom.MoliShadowDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 茉影龙渲染器：复用原版末影龙模型（{@link EnderDragonRenderer.DragonModel}）与整段渲染流程，
 * 仅把主体贴图换成 {@code moli_shadow_dragon.png}（龙头部正面 UV {@code (128,46) 16×16} 已贴成茉子头）。
 */
@OnlyIn(Dist.CLIENT)
public class MoliShadowDragonRenderer extends EntityRenderer<MoliShadowDragon> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("yuzusoft", "textures/entity/moli_shadow_dragon.png");
    private static final ResourceLocation DRAGON_EXPLODING_LOCATION =
            ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon_exploding.png");
    private static final ResourceLocation DRAGON_EYES_LOCATION =
            ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon_eyes.png");

    private static final RenderType RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final RenderType DECAL = RenderType.entityDecal(TEXTURE);
    private static final RenderType EYES = RenderType.eyes(DRAGON_EYES_LOCATION);
    private static final RenderType BEAM =
            RenderType.entitySmoothCutout(EnderDragonRenderer.CRYSTAL_BEAM_LOCATION);
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0) / 2.0);

    private final EnderDragonRenderer.DragonModel model;

    public MoliShadowDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.model = new EnderDragonRenderer.DragonModel(context.bakeLayer(ModelLayers.ENDER_DRAGON));
    }

    @Override
    public void render(MoliShadowDragon entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float f = (float) entity.getLatencyPos(7, partialTicks)[0];
        float f1 = (float) (entity.getLatencyPos(5, partialTicks)[1] - entity.getLatencyPos(10, partialTicks)[1]);
        poseStack.mulPose(Axis.YP.rotationDegrees(-f));
        poseStack.mulPose(Axis.XP.rotationDegrees(f1 * 10.0F));
        poseStack.translate(0.0F, 0.0F, 1.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        boolean hurt = entity.hurtTime > 0;
        this.model.prepareMobModel(entity, 0.0F, 0.0F, partialTicks);
        if (entity.dragonDeathTime > 0) {
            float deathProgress = (float) entity.dragonDeathTime / 200.0F;
            int color = FastColor.ARGB32.color(Mth.floor(deathProgress * 255.0F), -1);
            VertexConsumer explosionBuffer =
                    buffer.getBuffer(RenderType.dragonExplosionAlpha(DRAGON_EXPLODING_LOCATION));
            this.model.renderToBuffer(poseStack, explosionBuffer, packedLight, OverlayTexture.NO_OVERLAY, color);
            VertexConsumer decalBuffer = buffer.getBuffer(DECAL);
            this.model.renderToBuffer(poseStack, decalBuffer, packedLight, OverlayTexture.pack(0.0F, hurt));
        } else {
            VertexConsumer bodyBuffer = buffer.getBuffer(RENDER_TYPE);
            this.model.renderToBuffer(poseStack, bodyBuffer, packedLight, OverlayTexture.pack(0.0F, hurt));
        }

        VertexConsumer eyesBuffer = buffer.getBuffer(EYES);
        this.model.renderToBuffer(poseStack, eyesBuffer, packedLight, OverlayTexture.NO_OVERLAY);
        if (entity.dragonDeathTime > 0) {
            float deathCompletion = ((float) entity.dragonDeathTime + partialTicks) / 200.0F;
            poseStack.pushPose();
            poseStack.translate(0.0F, -1.0F, -2.0F);
            renderRays(poseStack, deathCompletion, buffer.getBuffer(RenderType.dragonRays()));
            renderRays(poseStack, deathCompletion, buffer.getBuffer(RenderType.dragonRaysDepth()));
            poseStack.popPose();
        }

        poseStack.popPose();
        if (entity.nearestCrystal != null) {
            poseStack.pushPose();
            float dx = (float) (entity.nearestCrystal.getX()
                    - Mth.lerp((double) partialTicks, entity.xo, entity.getX()));
            float dy = (float) (entity.nearestCrystal.getY()
                    - Mth.lerp((double) partialTicks, entity.yo, entity.getY()));
            float dz = (float) (entity.nearestCrystal.getZ()
                    - Mth.lerp((double) partialTicks, entity.zo, entity.getZ()));
            EnderDragonRenderer.renderCrystalBeams(dx, dy + EndCrystalRenderer.getY(entity.nearestCrystal, partialTicks),
                    dz, partialTicks, entity.tickCount, poseStack, buffer, packedLight);
            poseStack.popPose();
        }

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static void renderRays(PoseStack poseStack, float deathCompletion, VertexConsumer buffer) {
        poseStack.pushPose();
        float f = Math.min(deathCompletion > 0.8F ? (deathCompletion - 0.8F) / 0.2F : 0.0F, 1.0F);
        int color = FastColor.ARGB32.colorFromFloat(1.0F - f, 1.0F, 1.0F, 1.0F);
        int magenta = 16711935;
        RandomSource random = RandomSource.create(432L);
        Vector3f vertex = new Vector3f();
        Vector3f v1 = new Vector3f();
        Vector3f v2 = new Vector3f();
        Vector3f v3 = new Vector3f();
        Quaternionf quaternion = new Quaternionf();
        int count = Mth.floor((deathCompletion + deathCompletion * deathCompletion) / 2.0F * 60.0F);

        for (int i = 0; i < count; i++) {
            quaternion.rotationXYZ(
                            random.nextFloat() * (float) (Math.PI * 2),
                            random.nextFloat() * (float) (Math.PI * 2),
                            random.nextFloat() * (float) (Math.PI * 2))
                    .rotateXYZ(
                            random.nextFloat() * (float) (Math.PI * 2),
                            random.nextFloat() * (float) (Math.PI * 2),
                            random.nextFloat() * (float) (Math.PI * 2) + deathCompletion * (float) (Math.PI / 2));
            poseStack.mulPose(quaternion);
            float f1 = random.nextFloat() * 20.0F + 5.0F + f * 10.0F;
            float f2 = random.nextFloat() * 2.0F + 1.0F + f * 2.0F;
            v1.set(-HALF_SQRT_3 * f2, f1, -0.5F * f2);
            v2.set(HALF_SQRT_3 * f2, f1, -0.5F * f2);
            v3.set(0.0F, f1, f2);
            PoseStack.Pose pose = poseStack.last();
            buffer.addVertex(pose, vertex).setColor(color);
            buffer.addVertex(pose, v1).setColor(magenta);
            buffer.addVertex(pose, v2).setColor(magenta);
            buffer.addVertex(pose, vertex).setColor(color);
            buffer.addVertex(pose, v2).setColor(magenta);
            buffer.addVertex(pose, v3).setColor(magenta);
            buffer.addVertex(pose, vertex).setColor(color);
            buffer.addVertex(pose, v3).setColor(magenta);
            buffer.addVertex(pose, v1).setColor(magenta);
        }

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MoliShadowDragon entity) {
        return TEXTURE;
    }
}
