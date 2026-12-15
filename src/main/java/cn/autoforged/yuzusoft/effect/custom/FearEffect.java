package cn.autoforged.yuzusoft.effect.custom;

import cn.autoforged.yuzusoft.entity.custom.XiaoxiEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 恐惧：不断清空目标、远离跳舞的小希或玩家；攻击判定由 FearEvents 统一拦截。 */
public final class FearEffect extends MobEffect {
    private static final double FLEE_RANGE = 24.0D;
    private static final double FLEE_SPEED = 1.55D;
    private static final double FLEE_DISTANCE = 8.0D;

    public FearEffect() {
        super(MobEffectCategory.HARMFUL, 0x6E4B82);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 4 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity instanceof Mob mob)) {
            return true;
        }
        if (mob.getTarget() != null) {
            mob.setTarget(null);
        }
        Vec3 threat = threatPosition(mob);
        if (threat == null) {
            return true;
        }
        Vec3 away = new Vec3(mob.getX() - threat.x, 0.0D, mob.getZ() - threat.z);
        if (away.lengthSqr() < 0.05D) {
            away = new Vec3(mob.getRandom().nextFloat() - 0.5F, 0.0D, mob.getRandom().nextFloat() - 0.5F);
        }
        away = away.normalize();
        double x = mob.getX() + away.x * FLEE_DISTANCE;
        double z = mob.getZ() + away.z * FLEE_DISTANCE;
        mob.getMoveControl().setWantedPosition(x, mob.getY(), z, FLEE_SPEED);
        mob.getNavigation().moveTo(x, mob.getY(), z, FLEE_SPEED);
        return true;
    }

    /** 跳舞中的小希优先被视为威胁，因为她就是舞台的源头。 */
    private static Vec3 threatPosition(Mob mob) {
        AABB box = mob.getBoundingBox().inflate(FLEE_RANGE);
        List<XiaoxiEntity> dancers = mob.level()
                .getEntitiesOfClass(XiaoxiEntity.class, box, XiaoxiEntity::isDancing);
        XiaoxiEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (XiaoxiEntity dancer : dancers) {
            double distance = mob.distanceToSqr(dancer);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = dancer;
            }
        }
        if (nearest != null) {
            return nearest.position();
        }
        Player player = mob.level().getNearestPlayer(mob, FLEE_RANGE);
        return player == null ? null : player.position();
    }
}
