package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.effect.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * 「困惑」的索敌拦截。
 *
 * <p>{@link cn.autoforged.yuzusoft.effect.custom.ConfusionEffect} 只能每刻把目标改成同类，
 * 但怪物的索敌 Goal 会在同一刻稍后重新把玩家设为目标；这里统一在 {@code Mob#setTarget}
 * 的入口处拦截：被困惑的怪物只能锁定<b>同一种类</b>的同类，其它目标（玩家、玩家宠物、
 * 攻击者）一律取消，配合效果每刻清空 {@code lastHurtByMob} 实现「不反击攻击者」。</p>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class ConfusionEvents {
    private ConfusionEvents() {}

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (!mob.hasEffect(ModEffects.CONFUSION)) {
            return;
        }
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget == null) {
            return;
        }
        // 只允许锁同一种类的同类；其余目标（玩家 / 玩家阵营 / 跨种类）一律拒绝
        if (newTarget.getType() == mob.getType() && !CharmHelper.isPlayerSide(newTarget)) {
            return;
        }
        event.setCanceled(true);
    }
}
