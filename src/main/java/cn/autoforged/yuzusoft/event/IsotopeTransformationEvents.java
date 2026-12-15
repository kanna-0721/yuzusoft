package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.effect.IsotopeTransformations;
import cn.autoforged.yuzusoft.effect.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class IsotopeTransformationEvents {

    private IsotopeTransformationEvents() {
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        if (entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance instance = entity.getEffect(ModEffects.ISOTOPE_TRANSFORMATION);
        if (instance == null) {
            return;
        }
        if (entity.tickCount % 5 == 0 && entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(),
                    2, 0.25D, 0.25D, 0.25D, 0.0D);
        }
        if (instance.getDuration() <= 1 && entity instanceof Mob mob) {
            IsotopeTransformations.transform(mob, instance.getAmplifier());
        }
    }
}
