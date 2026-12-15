package cn.autoforged.yuzusoft.effect.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;

/**
 * 酒精中毒：每秒扣除目标「当前生命值」的一定比例。
 *
 * <p>I 级 20%/秒，II 级 30%/秒（扣的是当前生命值，不会直接扣死普通生物）。
 *
 * <p>特殊规则：
 * <ul>
 *   <li>朝武芳乃、马庭芦花、丛雨、幽灵丛雨、二条院羽月完全免疫（连效果都不会挂上，见 AlcoholPoisoningEvents）。</li>
 *   <li>所有猫、狼（无论是否驯服）以及御帝贵纪会被直接秒杀。</li>
 * </ul>
 */
public class AlcoholPoisoningEffect extends MobEffect {

    public AlcoholPoisoningEffect() {
        super(MobEffectCategory.HARMFUL, 0x7FA33C);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // 每 20 tick（1 秒）结算一次
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide()) {
            return true;
        }
        if (isImmune(entity)) {
            return true;
        }
        // 猫（含御帝贵纪）与狼（无论驯服与否）直接被酒精中毒秒杀
        if (entity instanceof Cat || entity instanceof Wolf || entity.getType() == ModEntities.CAT_0721.get()) {
            entity.kill();
            return true;
        }
        float ratio = amplifier >= 1 ? 0.30F : 0.20F;
        entity.hurt(entity.damageSources().magic(), entity.getHealth() * ratio);
        return true;
    }

    /** 这些角色免疫酒精中毒。 */
    public static boolean isImmune(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        return type == ModEntities.GUARDIAN.get()            // 丛雨
                || type == ModEntities.GHOST_MURASAME.get()  // 幽灵丛雨
                || type == ModEntities.GUARDIAN_TRADER.get() // 朝武芳乃
                || type == ModEntities.MANIWA_ROKA.get()     // 马庭芦花
                || type == ModEntities.WATER_SPIRIT.get();   // 二条院羽月
    }
}
