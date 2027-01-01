package cn.autoforged.yuzusoft.transformation.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 客户端渲染钩子：当玩家处于变身状态时，取消原版玩家模型渲染，
 * 改为渲染所选生物对应的实体模型（并补回名牌、玩家装备与手持物）。
 * 并入自独立模组 {@code mod_92152f0a}（变身法杖）。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, value = Dist.CLIENT)
public final class TransformationRenderHandler {
    /** 名牌最大显示距离（格），与原版一致。 */
    private static final double NAMEPLATE_RANGE = 64.0D;
    private static double lastScale = Double.NaN;
    /** 回收离开世界的玩家模型的计时器（每 20 刻一次）。 */
    private static int pruneTimer;

    private TransformationRenderHandler() {}

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        UUID uuid = player.getUUID();
        String id = ClientTransformation.get(uuid);
        if (id == null) return;
        EntityType<?> type = EntityType.byString(id).orElse(null);
        if (type == null) return;
        Level level = player.level();
        Entity model = ClientTransformation.model(uuid, type, level);
        if (model == null) return;

        // 取消原版玩家渲染，改用生物模型
        event.setCanceled(true);

        if (model instanceof LivingEntity living) {
            // 每游戏刻推进一次假实体，让蜘蛛腿、史莱姆跳动等依赖 tick 的动画也能动
            if (ClientTransformation.beginTick(uuid, player.tickCount)) {
                try {
                    living.tick();
                } catch (Throwable ignored) {
                    // 假实体只用于渲染，个别生物 tick 依赖服务端状态时忽略
                }
                living.walkAnimation.update(player.walkAnimation.speed(), 1.0F);
            }
        }

        // 同步位置与朝向，保证模型贴合玩家当前位置
        model.setPos(player.getX(), player.getY(), player.getZ());
        model.setYRot(player.getYRot());
        model.yRotO = player.yRotO;
        model.setXRot(player.getXRot());
        model.xRotO = player.xRotO;
        model.tickCount = player.tickCount;
        if (model instanceof LivingEntity living) {
            // 把玩家身上的装备与手持物同步给模型，渲染盔甲与手持物
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                living.setItemSlot(slot, player.getItemBySlot(slot));
            }
            living.yBodyRot = player.yBodyRot;
            living.yBodyRotO = player.yBodyRotO;
            living.yHeadRot = player.yHeadRot;
            living.yHeadRotO = player.yHeadRotO;
            living.hurtTime = player.hurtTime;
            living.hurtDuration = player.hurtDuration;
            living.deathTime = player.deathTime;
            living.setSprinting(player.isSprinting());
            living.setShiftKeyDown(player.isShiftKeyDown());
        }

        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        // poseStack 此时已平移到玩家位置，因此用 (0,0,0) 渲染即可
        dispatcher.render(model, 0.0D, 0.0D, 0.0D, player.getYRot(), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        // 取消原版渲染后名牌也一并消失，这里在模型头顶补回
        renderNameTag(player, model, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    /** 在变身模型头顶画玩家名牌（对齐原版名牌样式）。 */
    private static void renderNameTag(Player player, Entity model, PoseStack poseStack,
                                      MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.distanceToSqr(player) > NAMEPLATE_RANGE * NAMEPLATE_RANGE) return;
        Component name = player.getDisplayName();
        poseStack.pushPose();
        poseStack.translate(0.0D, model.getBbHeight() + 0.5D, 0.0D);
        poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(0.025F, -0.025F, 0.025F);
        Matrix4f matrix = poseStack.last().pose();
        Font font = mc.font;
        float x = (float) (-font.width(name) / 2);
        int background = (int) (mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        font.drawInBatch(name, x, 0.0F, 553648127, false, matrix, buffer,
                Font.DisplayMode.SEE_THROUGH, background, packedLight);
        font.drawInBatch(name, x, 0.0F, -1, false, matrix, buffer,
                Font.DisplayMode.NORMAL, 0, packedLight);
        poseStack.popPose();
    }

    /**
     * 原版 {@code ClientPacketListener.handleUpdateAttributes} 只写入属性值，不会重算实体尺寸，
     * 导致客户端 LocalPlayer 的 eyeHeight 不随 SCALE 变化，相机始终停在 1.62。
     * 这里在 SCALE 实际变动时补一次 refreshDimensions，让第一人称视高跟随变身形态。
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        AttributeInstance instance = player.getAttribute(Attributes.SCALE);
        double scale = instance == null ? 1.0D : instance.getValue();
        if (scale != lastScale) {
            lastScale = scale;
            player.refreshDimensions();
        }
        // 每 20 刻回收已离开当前世界的玩家（离开视野 / 退出服务器）的变身状态与渲染模型
        if (++pruneTimer >= 20) {
            pruneTimer = 0;
            Level level = Minecraft.getInstance().level;
            if (level != null) {
                Set<UUID> alive = new HashSet<>();
                for (Player p : level.players()) alive.add(p.getUUID());
                ClientTransformation.retain(alive);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientTransformation.clear();
        lastScale = Double.NaN;
        pruneTimer = 0;
    }
}
