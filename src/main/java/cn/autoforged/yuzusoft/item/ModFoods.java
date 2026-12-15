package cn.autoforged.yuzusoft.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;

public class ModFoods {
    public static final FoodProperties TAMAGOYAKI = new FoodProperties.Builder()
            .nutrition(4)
            .saturationModifier(0.6f)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1), 1.0f)
            .build();
    public static final FoodProperties DUMPLINGS = new FoodProperties.Builder()
            .nutrition(6)
            .saturationModifier(0.6f)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1.0f)
            .build();

    /** 水晶冰沙：8 点饱食度、12 点饱和度，并提供 30 秒水下呼吸与急迫；满饥饿也可食用。 */
    public static final FoodProperties CRYSTAL_SMOOTHIE = new FoodProperties.Builder()
            .nutrition(8)
            .saturationModifier(0.75f)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0), 1.0f)
            .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 600, 0), 1.0f)
            .build();

    /** 仙贝：8 点饱食度、12 点饱和度，满饥饿也可食用；额外攻击力加成在 SenbeiItem 里结算。 */
    public static final FoodProperties SENBEI = new FoodProperties.Builder()
            .nutrition(8)
            .saturationModifier(0.75f)
            .alwaysEdible()
            .build();

    // 血包不提供饱食度与饱和度，仅保留 alwaysEdible 以便满饥饿也能食用（用于恢复血量与吸收）
    public static final FoodProperties BLOOD_PACK_BASIC = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0f)
            .alwaysEdible()
            .build();

    public static final FoodProperties BLOOD_PACK_MID = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0f)
            .alwaysEdible()
            .build();

    public static final FoodProperties BLOOD_PACK_HIGH = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0f)
            .alwaysEdible()
            .build();
}
