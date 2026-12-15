package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CafeEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, CycloneSwordMod.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<NatsumeEntity>> NATSUME = ENTITIES.register("natsume", () -> EntityType.Builder.of(NatsumeEntity::new, MobCategory.CREATURE)
            .sized(0.6f, 1.8f).clientTrackingRange(10).build("natsume"));

    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    private CafeEntities() {}
}
