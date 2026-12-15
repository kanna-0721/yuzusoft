package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.entity.custom.DualFormMobEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 白雪乃爱（{@link DualFormMobEntity}）的友军保护：
 * 玩家的宠物（原版驯服动物 / 带主人的生物）与魅惑生物不会把乃爱当作攻击目标，
 * 近战、弹射物、范围伤害也一律不会落在她身上。
 *
 * <p>玩家本人不受此限制，仍可正常攻击乃爱。目标拦截在 LOWEST 执行，
 * 确保晚于魅惑系统的目标校正等处理，最终结果一定是"无目标"；伤害层在 HIGHEST
 * 兜底，覆盖箭矢飞行途中、爆炸/范围效果等不经过目标选择的伤害。</p>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class NoaAllyProtectionEvents {
    private NoaAllyProtectionEvents() {}

    /** 目标拦截：宠物 / 魅惑生物不允许锁定乃爱。 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof DualFormMobEntity)) {
            return;
        }
        if (isPlayerPetOrCharmed(event.getEntity())) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /** 伤害兜底：宠物 / 魅惑生物发起的伤害（含其射出的弹射物、范围伤害）不结算到乃爱身上。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof DualFormMobEntity)) {
            return;
        }
        // 弹射物/范围来源先取归属者（发射者/主人），取不到再退回直接实体
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) {
            attacker = event.getSource().getDirectEntity();
        }
        if (isPlayerPetOrCharmed(attacker)) {
            event.setCanceled(true);
            // 清掉可能残留的锁定，避免继续追着乃爱做出攻击动作
            if (attacker instanceof Mob mob && mob.getTarget() == event.getEntity()) {
                mob.setTarget(null);
            }
        }
    }

    /** 是否为玩家阵营的宠物或魅惑生物（玩家本人不算，Player 不是 Mob）。 */
    private static boolean isPlayerPetOrCharmed(@Nullable Entity entity) {
        return entity instanceof Mob mob && CharmHelper.isPlayerSide(mob);
    }
}
