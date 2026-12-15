package cn.autoforged.yuzusoft.elina;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 艾莉娜（并入自 Elina 工程）的物品与实体注册。
 * 原 Elina 工程把这几项写在 GeneratedMod 里，迁入后集中到本类，统一挂在 yuzusoft 命名空间下。
 */
public final class ElinaRegistry {
    private ElinaRegistry() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CycloneSwordMod.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, CycloneSwordMod.MODID);

    public static final DeferredItem<Item> EMERALD_TOKEN = ITEMS.register("emerald_token",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<EntityType<?>, EntityType<ElinaEntity>> ELINA =
            ENTITY_TYPES.register("elina", () -> EntityType.Builder.of(ElinaEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build("elina"));

    public static final DeferredItem<DeferredSpawnEggItem> ELINA_SPAWN_EGG = ITEMS.registerItem(
            "elina_spawn_egg",
            props -> new DeferredSpawnEggItem(ELINA, 0xEDE8EA, 0x632B37, props),
            new Item.Properties());

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
    }
}
