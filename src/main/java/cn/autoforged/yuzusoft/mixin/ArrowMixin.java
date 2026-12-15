package cn.autoforged.yuzusoft.mixin;

import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.potion.ModPotions;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.projectile.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 药箭上的同位转化不做八分之一压缩：命中后固定 10 秒。
 *
 * <p>原版 {@code Arrow#doPostHurtEffects} 会用 {@code mapDuration(d -> d / 8)}
 * 缩短药箭效果时长。
 */
@Mixin(Arrow.class)
public abstract class ArrowMixin {

    @Redirect(method = "doPostHurtEffects",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectInstance;mapDuration(Lit/unimi/dsi/fastutil/ints/Int2IntFunction;)I"))
    private int yuzusoft$keepIsotopeDuration(MobEffectInstance instance, Int2IntFunction mapper) {
        if (instance.is(ModEffects.ISOTOPE_TRANSFORMATION)) {
            return ModPotions.ISOTOPE_TRANSFORMATION_DURATION;
        }
        return instance.mapDuration(mapper);
    }
}
