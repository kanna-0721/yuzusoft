package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CafeBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CycloneSwordMod.MODID);
    public static final DeferredBlock<Block> COFFEE_MACHINE = BLOCKS.registerBlock("coffee_machine", CoffeeMachineBlock::new,
            BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> CAFE_OVEN = BLOCKS.registerBlock("cafe_oven", CafeOvenBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    private CafeBlocks() {}
}
