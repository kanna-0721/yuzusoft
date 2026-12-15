package cn.autoforged.yuzusoft.entity.ai;

import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * 和奏的近战目标：只有目标在 4 格内才启用；
 * 4 格外交给 {@link KariyaRangedAttackGoal} 的吉他音波。
 */
public class KariyaMeleeAttackGoal extends MeleeAttackGoal {

    private static final double MELEE_RANGE_SQR = 16.0D;

    private final KariyaWakanaEntity wakana;

    public KariyaMeleeAttackGoal(KariyaWakanaEntity mob, double speedModifier,
                                 boolean followingTargetEvenIfNotSeen) {
        super(mob, speedModifier, followingTargetEvenIfNotSeen);
        this.wakana = mob;
    }

    @Override
    public boolean canUse() {
        return this.withinMeleeRange() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return this.withinMeleeRange() && super.canContinueToUse();
    }

    private boolean withinMeleeRange() {
        LivingEntity target = this.wakana.getTarget();
        return target != null
                && target.isAlive()
                && this.wakana.distanceToSqr(target) <= MELEE_RANGE_SQR;
    }
}
