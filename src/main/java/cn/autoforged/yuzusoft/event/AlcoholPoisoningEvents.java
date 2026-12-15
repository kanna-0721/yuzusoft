package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.effect.custom.AlcoholPoisoningEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * 让部分角色完全免疫「酒精中毒」：连效果图标都不会挂上。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class AlcoholPoisoningEvents {

    @SubscribeEvent
    public static void onApplicable(MobEffectEvent.Applicable event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null
                && instance.is(ModEffects.ALCOHOL_POISONING)
                && AlcoholPoisoningEffect.isImmune(event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
