package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.particle.NoteRingOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 敲鼓的共用逻辑（并入自 toxic_drummer 工程）：21*21*21 范围判定、中毒效果、绿色音符环粒子。
 * 鼓手生物与玩家手持的鼓都走这里。
 */
public final class DrumBeats {
    /** 21*21*21 范围 → 以鼓点为中心 ±10.5 格 */
    public static final double HALF_RANGE = 10.5;
    /** 中毒时长：2 秒 = 40 游戏刻 */
    public static final int POISON_DURATION = 40;
    public static final int POISON_AMPLIFIER = 0;
    /** 鼓手敲鼓间隔：5 秒 = 100 刻 */
    public static final int MOB_BEAT_INTERVAL = 100;
    /** 玩家鼓冷却：10 秒 = 200 刻 */
    public static final int ITEM_COOLDOWN_TICKS = 200;

    private static final int RING_NOTES = 22;

    private DrumBeats() {
    }

    /** 只影响怪物（MONSTER 类别），不影响玩家与友方/中性生物 */
    public static boolean isHostileMob(LivingEntity entity) {
        return entity.isAlive()
            && !(entity instanceof Player)
            && entity.getType().getCategory() == MobCategory.MONSTER;
    }

    public static List<LivingEntity> findTargets(Level level, Vec3 center) {
        AABB area = new AABB(
            center.x - HALF_RANGE, center.y - HALF_RANGE, center.z - HALF_RANGE,
            center.x + HALF_RANGE, center.y + HALF_RANGE, center.z + HALF_RANGE);
        return level.getEntitiesOfClass(LivingEntity.class, area, DrumBeats::isHostileMob);
    }

    public static void applyPoison(List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(
                MobEffects.POISON, POISON_DURATION, POISON_AMPLIFIER, false, true));
        }
    }

    /** 绿色音符扩散环：整环只发一个网络包，方向由客户端粒子随机分配 */
    public static void spawnBeatRing(Level level, Vec3 center) {
        if (level.isClientSide) {
            for (int i = 0; i < RING_NOTES; i++) {
                level.addParticle(new NoteRingOptions(), center.x, center.y, center.z, 0.0, 0.0, 0.0);
            }
        } else if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new NoteRingOptions(), center.x, center.y, center.z,
                RING_NOTES, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
