package cn.autoforged.yuzusoft.mixin;

import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.potion.ModPotions;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 滞留药水的同位转化不被压缩为四分之一时长：每次生效都是完整的 10 秒。
 *
 * <p>原版 {@code AreaEffectCloud#tick} 会用 {@code mapDuration(d -> d / 4)}
 * 缩短滞留药水的效果时长。
 */
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin {

    @Redirect(method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectInstance;mapDuration(Lit/unimi/dsi/fastutil/ints/Int2IntFunction;)I"))
    private int yuzusoft$keepIsotopeDuration(MobEffectInstance instance, Int2IntFunction mapper) {
        if (instance.is(ModEffects.ISOTOPE_TRANSFORMATION)) {
            return ModPotions.ISOTOPE_TRANSFORMATION_DURATION;
        }
        return instance.mapDuration(mapper);
    }
}
