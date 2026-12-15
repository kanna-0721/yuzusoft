package cn.autoforged.yuzusoft.entity.ai;

import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * 目标在 4 格外、且当前无法用吉他远程时，主动接近目标。
 *
 * <p>没有吉他、好感不足、目标超出 24 格或没有视线时都会走到这里，
 * 避免和奏站在原地不追击；进入 4 格后交给近战目标。</p>
 */
public class KariyaApproachTargetGoal extends Goal {

    private static final double MELEE_RANGE_SQR = 16.0D;

    private final KariyaWakanaEntity mob;

    public KariyaApproachTargetGoal(KariyaWakanaEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (this.mob.distanceToSqr(target) <= MELEE_RANGE_SQR) {
            return false;
        }
        return !this.mob.canRangedAttack(target);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.repath();
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.mob.getNavigation().isDone() || this.mob.tickCount % 10 == 0) {
            this.repath();
        }
    }

    private void repath() {
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            this.mob.getNavigation().moveTo(target, 1.15D);
        }
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
    }
}
