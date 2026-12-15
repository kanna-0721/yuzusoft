package cn.autoforged.yuzusoft.potion;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.effect.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, CycloneSwordMod.MODID);

    /** 同位转化 I/II 的固定时长：200 tick = 10 秒（喷溅/滞留/药箭也不衰减）。 */
    public static final int ISOTOPE_TRANSFORMATION_DURATION = 200;

    /** 低度酒：反胃 5 秒。 */
    public static final int LOW_WINE_DURATION = 100;
    /** 高度酒：反胃 10 秒。 */
    public static final int STRONG_WINE_DURATION = 200;
    /** 低度酒：醉酒 I 持续 30 秒。 */
    public static final int LOW_WINE_DRUNK_DURATION = 600;
    /** 高度酒：醉酒 II 持续 60 秒。 */
    public static final int STRONG_WINE_DRUNK_DURATION = 1200;
    /** 低度酒酒液颜色（客户端药水渲染用）。 */
    public static final int LOW_WINE_COLOR = 0xD79A3A;
    /** 高度酒酒液颜色（客户端药水渲染用）。 */
    public static final int STRONG_WINE_COLOR = 0x9E2B25;

    public static final DeferredHolder<Potion, Potion> VULNERABILITY_POTION =
            POTIONS.register("vulnerability", () -> new Potion(
                    new MobEffectInstance(ModEffects.EFFECT_0721, 900, 0)
            ));

    public static final DeferredHolder<Potion, Potion> LONG_VULNERABILITY_POTION =
            POTIONS.register("long_vulnerability", () -> new Potion(
                    new MobEffectInstance(ModEffects.EFFECT_0721, 1800, 0)
            ));

    public static final DeferredHolder<Potion, Potion> STRONG_VULNERABILITY_POTION =
            POTIONS.register("strong_vulnerability", () -> new Potion(
                    new MobEffectInstance(ModEffects.EFFECT_0721, 600, 1)
            ));

    /** "防爆药水"：免疫爆炸伤害，时长对齐原版抗火（普通 3600 tick / 3:00）。 */
    public static final DeferredHolder<Potion, Potion> BLAST_PROTECTION_POTION =
            POTIONS.register("blast_protection", () -> new Potion(
                    new MobEffectInstance(ModEffects.BLAST_PROTECTION, 3600, 0)
            ));

    /** "延长型防爆药水"：时长对齐原版延长抗火（9600 tick / 8:00）。 */
    public static final DeferredHolder<Potion, Potion> LONG_BLAST_PROTECTION_POTION =
            POTIONS.register("long_blast_protection", () -> new Potion(
                    new MobEffectInstance(ModEffects.BLAST_PROTECTION, 9600, 0)
            ));

    /** "同位转化" I：只对怪物生效，10 秒后转化。 */
    public static final DeferredHolder<Potion, Potion> ISOTOPE_TRANSFORMATION_POTION =
            POTIONS.register("isotope_transformation", () -> new Potion(
                    new MobEffectInstance(ModEffects.ISOTOPE_TRANSFORMATION, ISOTOPE_TRANSFORMATION_DURATION, 0)
            ));

    /** "同位转化" II：友好生物也会转化（乃爱与驯服宠物除外），10 秒后转化。 */
    public static final DeferredHolder<Potion, Potion> ISOTOPE_TRANSFORMATION_II_POTION =
            POTIONS.register("isotope_transformation_ii", () -> new Potion(
                    new MobEffectInstance(ModEffects.ISOTOPE_TRANSFORMATION, ISOTOPE_TRANSFORMATION_DURATION, 1)
            ));

    /** "低度酒"：由小麦在水瓶里酿造。反胃 5 秒 + 醉酒 I 30 秒，并有 25% 概率附带酒精中毒 I。 */
    public static final DeferredHolder<Potion, Potion> LOW_WINE =
            POTIONS.register("low_wine", () -> new Potion(
                    new MobEffectInstance(MobEffects.CONFUSION, LOW_WINE_DURATION, 0),
                    new MobEffectInstance(ModEffects.DRUNK, LOW_WINE_DRUNK_DURATION, 0)
            ));

    /** "高度酒"：低度酒 + 萤石粉。反胃 10 秒 + 醉酒 II 60 秒，并有 50% 概率附带酒精中毒 II。 */
    public static final DeferredHolder<Potion, Potion> STRONG_WINE =
            POTIONS.register("strong_wine", () -> new Potion(
                    new MobEffectInstance(MobEffects.CONFUSION, STRONG_WINE_DURATION, 0),
                    new MobEffectInstance(ModEffects.DRUNK, STRONG_WINE_DRUNK_DURATION, 1)
            ));

    public static void register(IEventBus eventBus) {
        POTIONS.register(eventBus);
    }
}