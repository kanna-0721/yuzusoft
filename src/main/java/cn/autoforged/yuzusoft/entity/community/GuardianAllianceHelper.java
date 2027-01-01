package cn.autoforged.yuzusoft.entity.community;

import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.head.HeadAbilityTable;
import cn.autoforged.yuzusoft.head.MobHeadRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * 「守卫系」联盟判定：芳乃（GUARDIAN_TRADER）、丛雨（GUARDIAN）、乃爱（DUAL_FORM_MOB）、
 * 那优花（CHAZONO_NAYUKA）以及「顶着守卫系头颅的融合体」彼此不互殴。
 * <p>
 * 背景：守卫系原生物都不是 {@code Monster}，所以它们的「打怪」索敌不会打到彼此；
 * 但融合体的实体类型来自身体——只要身体是怪物（如欧丽叶），就会被丛雨 / 芳乃的
 * {@code NearestAttackableTargetGoal(Monster.class)} 当成怪物，包括芳乃头融合体自己
 * 召唤出来的丛雨——变成「自己召唤的丛雨打自己」。这里用 isAlliedTo 把守卫系与
 * 守卫头融合体归为盟友，原版索敌与 HurtByTargetGoal 会自动跳过它们。
 */
public final class GuardianAllianceHelper {
    private GuardianAllianceHelper() {}

    /** 实体类型本身是否为守卫系。 */
    public static boolean isGuardianType(EntityType<?> type) {
        return type == ModEntities.GUARDIAN.get()
                || type == ModEntities.GUARDIAN_TRADER.get()
                || type == ModEntities.DUAL_FORM_MOB.get()
                || type == ModEntities.CHAZONO_NAYUKA.get();
    }

    /** 头部生物是否为守卫系（头部档案带 HOSTILE_TO_MONSTERS 特性：芳乃 / 丛雨 / 乃爱 / 那优花）。 */
    public static boolean isGuardianHeadType(EntityType<?> headType) {
        return headType != null && HeadAbilityTable.hasTrait(headType, HeadAbilityTable.Trait.HOSTILE_TO_MONSTERS);
    }

    /** 融合生物且头部是守卫系头颅。 */
    public static boolean hasGuardianHead(LivingEntity entity) {
        if (!Boolean.TRUE.equals(entity.getData(ModAttachments.FUSION_BODY.get()))) {
            return false;
        }
        EntityType<?> headType = MobHeadRegistry.entityFor(entity.getItemBySlot(EquipmentSlot.HEAD).getItem());
        return isGuardianHeadType(headType);
    }

    /** 守卫系原生物或守卫系头颅融合体。 */
    public static boolean isGuardianAlly(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        return isGuardianType(living.getType()) || hasGuardianHead(living);
    }

    /** 两个不同个体是否都属于守卫系阵营。 */
    public static boolean areAllied(LivingEntity self, Entity other) {
        return self != other && isGuardianAlly(self) && isGuardianAlly(other);
    }
}
