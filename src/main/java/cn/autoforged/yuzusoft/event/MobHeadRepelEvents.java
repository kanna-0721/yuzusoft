package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.entity.ai.AvoidOwnHeadGoal;
import cn.autoforged.yuzusoft.head.MobHeadRegistry;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * 给「有对应头颅」的柚子社怪物挂上 {@link AvoidOwnHeadGoal}：
 * 主动远离自己那一款头颅方块，以及玩家主手/副手拿着的同款头颅。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class MobHeadRepelEvents {
    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        if (!(mob instanceof Monster)) {
            return;
        }
        MobSkullType skullType = MobHeadRegistry.skullFor(mob.getType());
        if (skullType == null) {
            return;
        }
        boolean alreadyAdded = mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof AvoidOwnHeadGoal);
        if (alreadyAdded) {
            return;
        }
        // 优先级 0：GoalSelector 只允许「更小数字」的 goal 抢占已运行 goal 的 MOVE 旗标，
        // 因此必须比这些怪物自身的攻击 goal（大多在 1~2）更靠前，否则战斗中永远排不上。
        mob.goalSelector.addGoal(0, new AvoidOwnHeadGoal(mob, skullType));
    }
}
