package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CafeBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, CycloneSwordMod.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoffeeMachineBlockEntity>> COFFEE_MACHINE = BLOCK_ENTITIES.register(
            "coffee_machine", () -> BlockEntityType.Builder.of(CoffeeMachineBlockEntity::new, CafeBlocks.COFFEE_MACHINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CafeOvenBlockEntity>> CAFE_OVEN = BLOCK_ENTITIES.register(
            "cafe_oven", () -> BlockEntityType.Builder.of(CafeOvenBlockEntity::new, CafeBlocks.CAFE_OVEN.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }

    private CafeBlockEntities() {}
}
