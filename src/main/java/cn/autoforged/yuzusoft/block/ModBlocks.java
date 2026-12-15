package cn.autoforged.yuzusoft.block;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.custom.AlarmBlock;
import cn.autoforged.yuzusoft.block.custom.GrandPianoBlock;
import cn.autoforged.yuzusoft.block.custom.MobHeadBlock;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.block.custom.MoliPortalBlock;
import cn.autoforged.yuzusoft.block.custom.MurasameBeaconBlock;
import cn.autoforged.yuzusoft.block.custom.MurasameBeaconBlockEntity;
import cn.autoforged.yuzusoft.pressure.PressureCookerBlock;
import cn.autoforged.yuzusoft.pressure.PressureCookerBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CycloneSwordMod.MODID);

    /** 方块实体类型（需要在方块之后注册，因此放在本类里）。 */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, CycloneSwordMod.MODID);

    public static final DeferredBlock<AlarmBlock> SUZUNE_ALARM = BLOCKS.register("suzune_alarm",
            () -> new AlarmBlock(BlockBehaviour.Properties.of()
                    .strength(0.5F)
                    .noOcclusion()
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<GrandPianoBlock> GRAND_PIANO = BLOCKS.register("grand_piano",
            () -> new GrandPianoBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)));

    /** 丛雨信标：功能与原版信标一致，效果等级 +1、持续时长翻倍。 */
    public static final DeferredBlock<MurasameBeaconBlock> MURASAME_BEACON = BLOCKS.register("murasame_beacon",
            () -> new MurasameBeaconBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEACON)));

    /**
     * 丛雨信标的方块实体类型。
     * 不能复用原版 {@code BlockEntityType.BEACON}：区块从 NBT 加载时走
     * {@code BlockEntityType.create()} 的原版工厂，会重新变成普通 {@code BeaconBlockEntity}，
     * 自定义的等级 / 效果逻辑就会丢失。自定义类型自带工厂，存档重载后仍是本类。
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MurasameBeaconBlockEntity>> MURASAME_BEACON_ENTITY =
            BLOCK_ENTITIES.register("murasame_beacon",
                    () -> BlockEntityType.Builder.of(MurasameBeaconBlockEntity::new, MURASAME_BEACON.get()).build(null));

    /** 茉地传送门：水平 3×3 传送面，复用原版 {@code TheEndPortalBlockEntity}。 */
    public static final DeferredBlock<MoliPortalBlock> MOLI_PORTAL = BLOCKS.register("moli_portal",
            () -> new MoliPortalBlock(MoliPortalBlock.createProperties()));

    /** 高压锅：熔炉式烹饪方块，4 倍速、只烧食物、红石充能免燃料，可被点燃爆炸。 */
    public static final DeferredBlock<PressureCookerBlock> PRESSURE_COOKER = BLOCKS.register("pressure_cooker",
            () -> new PressureCookerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PressureCookerBlockEntity>> PRESSURE_COOKER_ENTITY =
            BLOCK_ENTITIES.register("pressure_cooker",
                    () -> BlockEntityType.Builder.of(PressureCookerBlockEntity::new, PRESSURE_COOKER.get()).build(null));

    /** 全部生物头颅方块：对应生物死亡 1% 掉落，被闪电苦力怕炸死必掉。 */
    public static final Map<MobSkullType, DeferredBlock<MobHeadBlock>> HEADS =
            Collections.unmodifiableMap(createHeads());

    private static Map<MobSkullType, DeferredBlock<MobHeadBlock>> createHeads() {
        Map<MobSkullType, DeferredBlock<MobHeadBlock>> heads = new EnumMap<>(MobSkullType.class);
        for (MobSkullType type : MobSkullType.values()) {
            // 每个方块各自 new 一份 Properties，避免多个方块共享同一实例
            heads.put(type, BLOCKS.register(type.getHeadName(), () -> new MobHeadBlock(type,
                    BlockBehaviour.Properties.of()
                            .strength(0.5F)
                            .noOcclusion()
                            .sound(SoundType.STONE))));
        }
        return heads;
    }

    /** 按骷髅类型取对应的头颅方块。 */
    public static DeferredBlock<MobHeadBlock> head(MobSkullType type) {
        return HEADS.get(type);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }

    /**
     * 各头颅复用原版 SkullBlockEntity（BlockEntityType.SKULL），
     * 必须把方块追加进原版 BE 类型的合法方块集合，否则放置时
     * BlockEntity.validateBlockState 会抛 "Invalid block entity minecraft:skull"。
     */
    @SubscribeEvent
    public static void addValidBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.SKULL, HEADS.values().stream()
                .map(DeferredBlock::get)
                .toArray(Block[]::new));
        // 茉地传送门复用原版 END_PORTAL 方块实体，必须登记，否则放置时抛 "Invalid block entity minecraft:end_portal"
        event.modify(BlockEntityType.END_PORTAL, MOLI_PORTAL.get());
    }
}
