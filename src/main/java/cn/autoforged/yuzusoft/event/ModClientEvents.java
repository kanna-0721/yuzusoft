package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.client.DecapitatedBodyRenderHelper;
import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.config.ModConfig;
import cn.autoforged.yuzusoft.entity.custom.DualFormMobEntity;
import cn.autoforged.yuzusoft.network.payload.ChestplateAbilityPayload;
import cn.autoforged.yuzusoft.network.payload.DismountPayload;
import cn.autoforged.yuzusoft.network.payload.MountPayload;
import cn.autoforged.yuzusoft.network.payload.ToggleFormPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 检测 J 键按下并发送胸甲技能请求到服务端；R/X 键用于骑乘/脱离（乃爱本体或头部为乃爱的融合体）；
 * 并在渲染无头躯体时隐藏模型头部。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, value = Dist.CLIENT)
public class ModClientEvents {

    /** 启动后是否已强制应用过一次配置键位（options.txt 旧值恢复发生在 setup 之后，只能在这里兜底）。 */
    private static boolean descendKeyForced = false;

    /** 远距离形态切换的准星射线长度（格）。原版实体交互距离只有 3 格，悬浮中的乃爱够不到。 */
    private static final double RANGED_FORM_INTERACT_RANGE = 12.0D;
    /** 上一次发送远距离切换的客户端 tick，避免按住右键时连续切换。 */
    private static long lastRangedFormInteractTick = -100L;

    /**
     * 无头躯体是「真实生物实体 + 隐藏头部」，所以渲染前后临时把头部部件设为不可见。
     * 融合体（HEAD 槽里放着头颅方块物品）同样隐藏原头部，让
     * {@code CustomHeadLayer} 画出的头颅直接替换它，而不是叠在原头部上。
     */
    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (!shouldHideModelHead(event.getEntity())) {
            return;
        }
        DecapitatedBodyRenderHelper.setVisible(
                DecapitatedBodyRenderHelper.headParts(event.getRenderer()), false);
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (!shouldHideModelHead(event.getEntity())) {
            return;
        }
        DecapitatedBodyRenderHelper.setVisible(
                DecapitatedBodyRenderHelper.headParts(event.getRenderer()), true);
    }

    /**
     * 是否需要隐藏模型头部：
     * <ol>
     *   <li>无头躯体（{@code DECAPITATED_BODY}）；</li>
     *   <li>HEAD 槽放着「方块物品 + {@link AbstractSkullBlock}」的生物——这正是原版
     *       {@code CustomHeadLayer} 会画出头颅的条件，融合体也属于这一类。</li>
     * </ol>
     * 玩家与盔甲架不处理，避免影响玩家自己戴头颅。
     */
    private static boolean shouldHideModelHead(LivingEntity entity) {
        if (entity.hasData(ModAttachments.DECAPITATED_BODY)) {
            return true;
        }
        if (!(entity instanceof Mob)) {
            return false;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        return head.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof AbstractSkullBlock;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        // 首帧强制应用配置里的下降键，覆盖 options.txt 恢复的旧绑定（如旧版本遗留的 X 键）。
        // 不依赖玩家是否进入世界：标题界面第一 tick 就执行，早于玩家查看按键设置。
        if (!descendKeyForced) {
            descendKeyForced = true;
            ModKeyMappings.DUALFORM_DESCEND_KEY.get()
                .setKey(InputConstants.getKey(ModConfig.DUALFORM_DESCEND_KEY.get()));
        }

        if (mc.player == null) {
            return;
        }

        while (ModKeyMappings.CHESTPLATE_ABILITY_KEY.get().consumeClick()) {
            PacketDistributor.sendToServer(new ChestplateAbilityPayload());
        }

        while (ModKeyMappings.MOUNT_KEY.get().consumeClick()) {
            if (mc.player.isPassenger()) continue;
            Mob target = findNearestRideable(mc.player.position(), 5.0);
            if (target != null) {
                PacketDistributor.sendToServer(new MountPayload(target.getId()));
            }
        }

        while (ModKeyMappings.DISMOUNT_KEY.get().consumeClick()) {
            if (!mc.player.isPassenger()) continue;
            if (isRideable(mc.player.getVehicle())) {
                PacketDistributor.sendToServer(new DismountPayload());
            }
        }
    }

    /**
     * 远距离形态切换：乃爱悬浮时在 3 格交互距离之外，原版准星选中不了她。
     * 空手右键、准星射线 12 格内指向悬浮中的乃爱时接管本次点击，发送切换请求；
     * 其余情况（有物品、选中了别的实体、请求被方块遮挡）保持原版行为。
     */
    @SubscribeEvent
    public static void onInteractionKeyMapping(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.isPassenger()) {
            return;
        }
        // 与近距离形态切换保持一致：只接受空手右键
        if (!mc.player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            return;
        }
        // 准星已经选到实体（3 格内）时交给原版 mobInteract 处理
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
            return;
        }

        Vec3 eye = mc.player.getEyePosition();
        Vec3 end = eye.add(mc.player.getViewVector(1.0F).scale(RANGED_FORM_INTERACT_RANGE));
        DualFormMobEntity target = findLookedAtStormingNoa(eye, end);
        if (target == null) {
            return;
        }
        // 有方块挡在更近的位置时视为被遮挡，不接管
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK
                && mc.hitResult.getLocation().distanceToSqr(eye) < eye.distanceToSqr(target.position())) {
            return;
        }
        long now = mc.level.getGameTime();
        if (now - lastRangedFormInteractTick < 10L) {
            return;
        }
        lastRangedFormInteractTick = now;
        PacketDistributor.sendToServer(new ToggleFormPayload(target.getId()));
        event.setCanceled(true);
    }

    /** 沿视线找最近的一只悬浮（风暴形态）乃爱。 */
    @Nullable
    private static DualFormMobEntity findLookedAtStormingNoa(Vec3 eye, Vec3 end) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        DualFormMobEntity nearest = null;
        double nearestSqr = Double.MAX_VALUE;
        for (DualFormMobEntity candidate : mc.level.getEntitiesOfClass(DualFormMobEntity.class,
                new AABB(eye, end).inflate(1.0D),
                entity -> entity.isAlive() && entity.isStormMode())) {
            var clip = candidate.getBoundingBox().inflate(0.3D).clip(eye, end);
            if (clip.isEmpty()) {
                continue;
            }
            double distSqr = clip.get().distanceToSqr(eye);
            if (distSqr < nearestSqr) {
                nearestSqr = distSqr;
                nearest = candidate;
            }
        }
        return nearest;
    }

    /** 找附近可骑乘的目标：乃爱本体，或头部为乃爱的融合体。 */
    private static Mob findNearestRideable(Vec3 pos, double range) {        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;

        AABB area = new AABB(pos.x - range, pos.y - range, pos.z - range,
                pos.x + range, pos.y + range, pos.z + range);
        List<Mob> mobs = mc.level.getEntitiesOfClass(Mob.class, area);

        Mob nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Mob mob : mobs) {
            if (!isRideable(mob)) continue;
            double dist = mob.position().distanceToSqr(pos);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = mob;
            }
        }
        return nearest;
    }

    /** 该实体当前是否可骑乘（乃爱本体不处于愤怒状态，或头部为乃爱的融合体）。 */
    private static boolean isRideable(@Nullable Entity entity) {
        if (entity instanceof DualFormMobEntity dual) {
            return !dual.isAngry();
        }
        return entity instanceof Mob mob
                && Boolean.TRUE.equals(mob.getExistingDataOrNull(ModAttachments.FUSION_RIDEABLE));
    }
}

