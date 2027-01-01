package cn.autoforged.yuzusoft.effect.custom;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * 困惑：茶园那优花演奏唱片时，16 格内的怪物持续获得的状态。
 *
 * <p>被困惑的怪物会忘掉当前目标，改为攻击<b>同一种类</b>的同类（没有同类就原地发呆）；
 * 挨打也不反击攻击者——每刻清掉 {@code lastHurtByMob}，让 {@code HurtByTargetGoal} 无法锁定玩家。
 * 只对怪物（{@link Monster}）生效。</p>
 */
public final class ConfusionEffect extends MobEffect {

    /** 寻找同类的范围（格）。 */
    private static final double SEARCH_RANGE = 32.0D;

    public ConfusionEffect() {
        super(MobEffectCategory.HARMFUL, 0x8C6BD8);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity instanceof Monster monster)) {
            return true;
        }
        if (monster.level().isClientSide()) {
            return true;
        }
        // 不反击攻击者：清掉仇恨来源，HurtByTargetGoal 每刻都会读它
        monster.setLastHurtByMob(null);
        LivingEntity sameType = findSameType(monster);

        // 监守者（Warden）覆写了 getTarget()，只认 brain 里的 ATTACK_TARGET，
        // 根本不看 Mob.target；同时它的攻击由愤怒值驱动，必须一起压掉，否则会立刻重新锁玩家。
        if (monster instanceof Warden warden) {
            LivingEntity currentTarget = warden.getTarget();
            if (currentTarget != null && warden.getAngerLevel().isAngry()) {
                warden.clearAnger(currentTarget);
            }
            if (sameType != null && sameType != currentTarget) {
                warden.setAttackTarget(sameType);
            } else if (sameType == null) {
                warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            return true;
        }

        LivingEntity target = monster.getTarget();
        if (target != null && target.getType() == monster.getType() && target.isAlive()) {
            return true;
        }
        monster.setTarget(sameType);
        return true;
    }

    /** 最近的一只同类（排除自己与玩家阵营）；没有则返回 null（发呆）。 */
    @Nullable
    private static LivingEntity findSameType(Monster monster) {
        AABB area = monster.getBoundingBox().inflate(SEARCH_RANGE);
        LivingEntity nearest = null;
        double nearestSqr = SEARCH_RANGE * SEARCH_RANGE;
        for (LivingEntity candidate : monster.level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (candidate == monster || !candidate.isAlive() || candidate.isSpectator()) {
                continue;
            }
            if (candidate.getType() != monster.getType() || CharmHelper.isPlayerSide(candidate)) {
                continue;
            }
            double distanceSqr = monster.distanceToSqr(candidate);
            if (distanceSqr < nearestSqr) {
                nearestSqr = distanceSqr;
                nearest = candidate;
            }
        }
        return nearest;
    }
}
