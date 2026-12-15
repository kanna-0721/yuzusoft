package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CoffeeModEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(CafeEntities.NATSUME.get(), NatsumeEntity.createAttributes().build());
    }

    private CoffeeModEvents() {}
}
