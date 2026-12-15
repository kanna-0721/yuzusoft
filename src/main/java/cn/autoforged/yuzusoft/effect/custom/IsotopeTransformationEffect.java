package cn.autoforged.yuzusoft.effect.custom;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 「同位转化」：持续 10 秒后把柚子社生物转化为转化表中的下一个形态。
 *
 * <p>实际转化与绿色粒子在 {@code event.IsotopeTransformationEvents} 中处理；
 * 这个效果只负责携带等级（I / II）与剩余时间。
 */
public class IsotopeTransformationEffect extends MobEffect {
    public IsotopeTransformationEffect() {
        super(MobEffectCategory.HARMFUL, 0x39FF14);
    }
}
