package cn.autoforged.yuzusoft.effect.custom;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.effect.ModEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 醉酒：攻速与近战伤害提升。
 *
 * <p>I 级：攻速 +50%、近战伤害 +20%，施加时 25% 概率附带 5 秒酒精中毒 I；
 * II 级：攻速 +100%、近战伤害 +40%，施加时 50% 概率附带 5 秒酒精中毒 II。
 *
 * <p>概率在 {@link #onEffectStarted} 中掷骰。{@code addEffect} 每次调用都会触发
 * onEffectStarted（含效果刷新），因此重复饮用/被喷溅命中都会重新判定。
 */
public class DrunkEffect extends MobEffect {
    private static final ResourceLocation ATTACK_SPEED_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "effect.drunk.attack_speed");
    private static final ResourceLocation ATTACK_DAMAGE_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "effect.drunk.attack_damage");

    /** 酒精中毒固定 5 秒。 */
    private static final int POISONING_DURATION = 100;

    public DrunkEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD98E2B);
        // 攻速：I 级 +50%，II 级 +100%
        this.addAttributeModifier(Attributes.ATTACK_SPEED, ATTACK_SPEED_MODIFIER_ID,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                amplifier -> amplifier >= 1 ? 1.0D : 0.5D);
        // 近战伤害：I 级 +20%，II 级 +40%
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_MODIFIER_ID,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                amplifier -> amplifier >= 1 ? 0.4D : 0.2D);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        super.onEffectStarted(entity, amplifier);
        if (entity.level().isClientSide()) {
            return;
        }
        boolean strong = amplifier >= 1;
        float chance = strong ? 0.5F : 0.25F;
        if (entity.getRandom().nextFloat() < chance) {
            entity.addEffect(new MobEffectInstance(ModEffects.ALCOHOL_POISONING,
                    POISONING_DURATION, strong ? 1 : 0));
        }
    }
}
