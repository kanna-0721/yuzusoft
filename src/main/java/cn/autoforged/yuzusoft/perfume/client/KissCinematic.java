package cn.autoforged.yuzusoft.perfume.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 亲吻镜头演出（纯客户端状态机）：
 * 不切换视角模式，而是在当前视角下把镜头快速拉向目标嘴部并大幅收缩视野（特写），
 * 短暂定格后恢复；全程只修正渲染相机角度与 FOV，不改动玩家的实际朝向。
 */
public final class KissCinematic {
    /** 0.5 秒快速推镜（10 tick）。 */
    private static final int ZOOM_IN_TICKS = 10;
    /** 推到最近后的定格时间。 */
    private static final int HOLD_TICKS = 24;
    /** 拉回的退场时间（0.3 秒，比推镜更快）。 */
    private static final int FADE_OUT_TICKS = 6;
    /** 收缩到最紧时的 FOV 倍率（视野收缩到原来的 30%，特写更近）。 */
    private static final float MAX_ZOOM_FOV_SCALE = 0.30F;

    private static int targetId = -1;
    private static int tick = 0;

    private KissCinematic() {
    }

    public static boolean isActive() {
        return targetId >= 0;
    }

    public static void start(int entityId) {
        targetId = entityId;
        tick = 0;
    }

    public static void tick(Minecraft mc) {
        if (!isActive()) {
            return;
        }
        if (mc.level == null || mc.player == null || mc.player.isRemoved()) {
            end();
            return;
        }
        Entity target = mc.level.getEntity(targetId);
        if (target == null || target.isRemoved()) {
            end();
            return;
        }
        tick++;
        if (tick > ZOOM_IN_TICKS + HOLD_TICKS + FADE_OUT_TICKS) {
            end();
        }
    }

    public static void end() {
        targetId = -1;
        tick = 0;
    }

    /**
     * 在渲染层把相机角度朝目标嘴部偏转，偏转量与 FOV 收缩同步（0 = 不动，1 = 完全对准嘴部）。
     * 只改渲染相机，玩家自身的 yaw / pitch 不受影响，演出结束后自然回到玩家当前的视线。
     */
    public static void applyCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Entity target = mc.level.getEntity(targetId);
        if (target == null || target.isRemoved()) {
            return;
        }
        float p = progress();
        if (p <= 0.0F) {
            return;
        }
        float partialTick = (float) event.getPartialTick();
        Vec3 eye = mc.player.getEyePosition(partialTick);
        Vec3 face = facePos(target, partialTick);
        double dx = face.x - eye.x;
        double dy = face.y - eye.y;
        double dz = face.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        // MC 的 yaw 约定：atan2(dz, dx) - 90；pitch 向下为负
        float aimYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float aimPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        float currentYaw = event.getYaw();
        float currentPitch = event.getPitch();
        event.setYaw(currentYaw + Mth.wrapDegrees(aimYaw - currentYaw) * p);
        event.setPitch(Mth.clamp(currentPitch + (aimPitch - currentPitch) * p, -90.0F, 90.0F));
    }

    /**
     * 当前应乘到 FOV 上的倍率；返回 <=0 表示镜头未激活。
     */
    public static float fovScale() {
        if (!isActive()) {
            return 0.0F;
        }
        return 1.0F - (1.0F - MAX_ZOOM_FOV_SCALE) * progress();
    }

    /** 0 → 1（推近）→ 1（定格）→ 0（拉回）的平滑进度。 */
    private static float progress() {
        if (tick <= ZOOM_IN_TICKS) {
            // 前段快、末段缓：右键的瞬间镜头就已经开始推近，不会等爱心粒子飘出来才有反应
            return easeOut(tick / (float) ZOOM_IN_TICKS);
        } else if (tick <= ZOOM_IN_TICKS + HOLD_TICKS) {
            return 1.0F;
        } else {
            // 拉回也前段快：定格一结束就迅速退镜，而不是先慢慢挪一点
            return 1.0F - easeOut((tick - ZOOM_IN_TICKS - HOLD_TICKS) / (float) FADE_OUT_TICKS);
        }
    }

    /** 目标脸部的插值世界坐标：取眼部高度再下移约 10% 身高（鼻梁/嘴部之间），避免镜头压到胸口。 */
    private static Vec3 facePos(Entity target, float partialTick) {
        Vec3 pos = target.getPosition(partialTick);
        return new Vec3(
                pos.x,
                pos.y + target.getEyeHeight() - target.getBbHeight() * 0.10D,
                pos.z);
    }

    /** 前段快、末段缓的缓出曲线，用于推镜起步与迅速退镜。 */
    private static float easeOut(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        float inv = 1.0F - t;
        return 1.0F - inv * inv;
    }
}
