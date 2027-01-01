package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.head.MobHeadRegistry;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 融合生物的伤害修正：照拄头部生物的特性。
 * <p>
 * 目前只有一条：顶着「欧丽叶头」的融合体免疫爆炸伤害——欧丽叶本体
 * （{@code TakadateOrieEntity.hurt}）对 {@code IS_EXPLOSION} 直接返回 false，
 * 否则它抛出的高压锅（爆炸半径 8 格）贴脸引爆时会把自己炸死；
 * 融合体的身体换成了别的生物（如芳乃），不再有那份免疫，所以这里补上。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class FusionDamageEvents {
    private FusionDamageEvents() {}

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            return;
        }
        if (isOrieHeadedFusion(entity)) {
            event.setCanceled(true);
        }
    }

    /** 欧丽叶头融合体（含重载后丢了 FUSION_BODY 标记、但仍静音且顶着欧丽叶头的情形）。 */
    private static boolean isOrieHeadedFusion(LivingEntity entity) {
        boolean fusion = Boolean.TRUE.equals(entity.getData(ModAttachments.FUSION_BODY.get()))
                || entity.isSilent();
        if (!fusion) {
            return false;
        }
        return MobHeadRegistry.entityFor(entity.getItemBySlot(EquipmentSlot.HEAD).getItem())
                == ModEntities.TAKADATE_ORIE.get();
    }
}
