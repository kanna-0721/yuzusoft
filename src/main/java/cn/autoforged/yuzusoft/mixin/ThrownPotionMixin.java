package cn.autoforged.yuzusoft.mixin;

import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.potion.ModPotions;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 喷溅药水的同位转化不受距离衰减：范围内任何生物都获得完整的 10 秒。
 *
 * <p>原版 {@code ThrownPotion#applySplash} 会用
 * {@code mapDuration(d -> (int)(scale * d + 0.5))} 按距离缩短时长，
 * 最远距离还会因 {@code endsWithin(20)} 直接丢弃。这里对流式药水中的
 * 「同位转化」跳过缩放，保证固定 {@link ModPotions#ISOTOPE_TRANSFORMATION_DURATION}。
 */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {

    @Redirect(method = "applySplash",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectInstance;mapDuration(Lit/unimi/dsi/fastutil/ints/Int2IntFunction;)I"))
    private int yuzusoft$keepIsotopeDuration(MobEffectInstance instance, Int2IntFunction mapper) {
        if (instance.is(ModEffects.ISOTOPE_TRANSFORMATION)) {
            return ModPotions.ISOTOPE_TRANSFORMATION_DURATION;
        }
        return instance.mapDuration(mapper);
    }
}
