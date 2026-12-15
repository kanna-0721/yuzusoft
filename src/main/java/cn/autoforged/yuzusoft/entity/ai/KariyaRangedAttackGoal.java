package cn.autoforged.yuzusoft.entity.ai;

import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * 和奏的远程攻击目标：主手有吉他、好感度 ≥ 300 且目标在 24 格内时，
 * 定期发射音波（伤害取 {@link KariyaWakanaEntity#getRangedDamage()}）。
 */
public class KariyaRangedAttackGoal extends Goal {

    /** 4 格以内交给近战，超过 4 格才远程。 */
    private static final double MIN_RANGE_SQR = 16.0D;
    private static final int COOLDOWN_TICKS = 40;

    private final KariyaWakanaEntity mob;
    private int cooldown;

    public KariyaRangedAttackGoal(KariyaWakanaEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        return this.mob.distanceToSqr(target) > MIN_RANGE_SQR
                && this.mob.canRangedAttack(target);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.cooldown = 20;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (--this.cooldown <= 0) {
            this.cooldown = COOLDOWN_TICKS;
            this.mob.performRangedAttack(target, 1.0F);
        }
    }
}
