package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.pressure.PressureCookerBlock;
import cn.autoforged.yuzusoft.pressure.PrimedPressureCookerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 已点燃高压锅的渲染器：沿用 TNT 的放大脉冲与白闪效果；
 * 模型固定使用 {@link PressureCookerBlock#PRIMED} 状态的通体红色贴图。
 */
public class PrimedPressureCookerRenderer extends EntityRenderer<PrimedPressureCookerEntity> {
    private final BlockRenderDispatcher blockRenderer;
    private final BlockState primedState;

    public PrimedPressureCookerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.blockRenderer = context.getBlockRenderDispatcher();
        this.primedState = ModBlocks.PRESSURE_COOKER.get().defaultBlockState()
                .setValue(PressureCookerBlock.PRIMED, Boolean.TRUE)
                .setValue(PressureCookerBlock.FACING, Direction.NORTH);
    }

    @Override
    public void render(PrimedPressureCookerEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.5F, 0.0F);
        int fuse = entity.getFuse();
        if ((float) fuse - partialTicks + 1.0F < 10.0F) {
            float scale = 1.0F - ((float) fuse - partialTicks + 1.0F) / 10.0F;
            scale = Mth.clamp(scale, 0.0F, 1.0F);
            scale *= scale;
            scale *= scale;
            float grown = 1.0F + scale * 0.3F;
            poseStack.scale(grown, grown, grown);
        }

        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.translate(-0.5F, -0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        TntMinecartRenderer.renderWhiteSolidBlock(this.blockRenderer, this.primedState, poseStack, buffer,
                packedLight, fuse / 5 % 2 == 0);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PrimedPressureCookerEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
