package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructureTypes {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
        DeferredRegister.create(Registries.STRUCTURE_TYPE, CycloneSwordMod.MODID);

    // 显式类型辅助，避免对 StructureType<?> 的通配符捕获推断报错
    private static final StructureType<CafeStructure> CAFE_TYPE = () -> CafeStructure.CODEC;

    public static final DeferredHolder<StructureType<?>, StructureType<CafeStructure>> CAFE =
        STRUCTURE_TYPES.register("cafe", () -> CAFE_TYPE);

    public static void register(IEventBus bus) {
        STRUCTURE_TYPES.register(bus);
    }

    private ModStructureTypes() {}
}
