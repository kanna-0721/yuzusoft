package cn.autoforged.yuzusoft;

import cn.autoforged.yuzusoft.advancement.ModCriteria;
import cn.autoforged.yuzusoft.charm.CharmEvents;
import cn.autoforged.yuzusoft.charm.CharmRegistry;
import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.component.ModDataComponents;
import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.config.ModConfig;
import cn.autoforged.yuzusoft.config.WaterSpiritConfig;
import cn.autoforged.yuzusoft.config.YuzusoftConfig;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.elina.ElinaRegistry;
import cn.autoforged.yuzusoft.elina.ElinaSounds;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.event.FearEvents;
import cn.autoforged.yuzusoft.event.NaturalSpawnGate;
import cn.autoforged.yuzusoft.event.ProjectileReflectHandler;
import cn.autoforged.yuzusoft.event.SpiritInteractionHandler;
import cn.autoforged.yuzusoft.item.ModArmorMaterials;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.menu.ModMenus;
import cn.autoforged.yuzusoft.natsume.CafeBlockEntities;
import cn.autoforged.yuzusoft.natsume.CafeBlocks;
import cn.autoforged.yuzusoft.natsume.CafeEntities;
import cn.autoforged.yuzusoft.natsume.CafeItems;
import cn.autoforged.yuzusoft.natsume.CafeMenus;
import cn.autoforged.yuzusoft.natsume.CafeRecipes;
import cn.autoforged.yuzusoft.natsume.CoffeeSounds;
import cn.autoforged.yuzusoft.natsume.ModStructurePieceTypes;
import cn.autoforged.yuzusoft.natsume.ModStructureTypes;
import cn.autoforged.yuzusoft.particle.ModParticles;
import cn.autoforged.yuzusoft.pressure.PressureCookerEvents;
import cn.autoforged.yuzusoft.pressure.PressureMenus;
import cn.autoforged.yuzusoft.pressure.PressureRecipes;
import cn.autoforged.yuzusoft.perfume.PerfumeKissEvents;
import cn.autoforged.yuzusoft.potion.ModPotions;
import cn.autoforged.yuzusoft.recipe.ModRecipes;
import cn.autoforged.yuzusoft.sound.ModSounds;
import cn.autoforged.yuzusoft.ui.ModTabs;
import cn.autoforged.yuzusoft.worldgen.ModSpawnPlacements;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CycloneSwordMod.MODID)
public class CycloneSwordMod {
    public static final String MODID = "yuzusoft";

    public CycloneSwordMod(IEventBus modEventBus, ModContainer modContainer) {
        // 注册 CLIENT 配置（配置界面由客户端类 CycloneSwordModClient 提供）
        modContainer.registerConfig(Type.CLIENT, ModConfig.SPEC);
        // 水灵（J 工程并入）：SERVER 配置（水弹/吸水/格挡参数）
        modContainer.registerConfig(Type.SERVER, WaterSpiritConfig.SPEC);
        // Yuzusoft 总配置（SERVER 型）：是否自然生成模组生物
        // 需指定独立文件名，避免与同为 SERVER 型的 WaterSpiritConfig 撞名（yuzusoft-server.toml）
        modContainer.registerConfig(Type.SERVER, YuzusoftConfig.SPEC, "yuzusoft-natural-spawns.toml");
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.register(modEventBus);
        // 自定义成就触发器（伞反弹击杀 / 融合 / 莉莉子礼物 / 七海治疗）
        ModCriteria.register(modEventBus);
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModSounds.register(modEventBus);
        // 毒鼓手（toxic_drummer 工程并入）：音符环粒子类型
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModTabs.CREATIVE_TABS.register(modEventBus);
        ModPotions.register(modEventBus);
        ModRecipes.register(modEventBus);
        // 生物盔甲编辑器（mob_armor）菜单
        ModMenus.register(modEventBus);
        // 阴影刺客专属刷怪判定（亮度=0）——实际登记在 RegisterSpawnPlacementsEvent（EntityAttributeHandler）
        ModSpawnPlacements.register();
        // 魅惑系统（并入自 bottle_of_charm）：注册对象 + 服务端事件
        CharmRegistry.init(modEventBus);
        NeoForge.EVENT_BUS.register(CharmEvents.class);
        // 水灵（J 工程并入）：服务端事件——弹射物反弹扫描 + 玩家与水灵交互（桶/瓶取水）
        NeoForge.EVENT_BUS.addListener(ProjectileReflectHandler::onServerTick);
        NeoForge.EVENT_BUS.addListener(SpiritInteractionHandler::onEntityInteract);
        // 自然刷怪门控（YuzusoftConfig.enableNaturalSpawns）
        NeoForge.EVENT_BUS.addListener(NaturalSpawnGate::onFinalizeSpawn);
        // 小希（并入自 xi 工程）：恐惧护符命中 / 恐惧中无法攻击 / 不再锁定目标
        NeoForge.EVENT_BUS.addListener(FearEvents::onPlayerAttack);
        NeoForge.EVENT_BUS.addListener(FearEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(FearEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(FearEvents::onChangeTarget);
        // ---- 夏目咖啡馆（并入自 natsume 工程）----
        // 注册项涵盖：物品/方块/BE/菜单/烤箱配方/实体/音效/结构类型与结构片类型
        // 实体属性与刷怪规则由 CoffeeModEvents（@EventBusSubscriber MOD）自动登记，
        // 客户端渲染与菜单界面由 CoffeeClientEvents（@EventBusSubscriber CLIENT）自动登记。
        CafeItems.register(modEventBus);
        CafeBlocks.register(modEventBus);
        CafeMenus.register(modEventBus);
        CafeRecipes.register(modEventBus);
        CafeBlockEntities.register(modEventBus);
        CafeEntities.register(modEventBus);
        CoffeeSounds.register(modEventBus);
        ModStructurePieceTypes.register(modEventBus);
        ModStructureTypes.register(modEventBus);
        // ---- 艾莉娜（并入自 Elina 工程）----
        // 实体属性 / 刷怪规则登记在 EntityAttributeHandler；聊天监听与退出清理由 ElinaEvents 自动登记。
        ElinaRegistry.register(modEventBus);
        ElinaSounds.SOUND_EVENTS.register(modEventBus);
        // ---- 香水亲吻（并入自 kiss 工程）----
        // 物品/音效统一登记在 ModItems / ModSounds，S2C 镜头包登记在 ModPayloads
        // 亲吻成功后会发出 api.KissEvent，CG 掉落由附属模组 yuzusoftcg 监听
        NeoForge.EVENT_BUS.addListener(PerfumeKissEvents::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(PerfumeKissEvents::onServerTick);
        // ---- 高压锅 / 高楯欧丽叶：方块与方块实体登记在 ModBlocks，配方与菜单在此登记 ----
        PressureRecipes.register(modEventBus);
        PressureMenus.register(modEventBus);
        // 被高压锅炸死的动物改掉熟肉
        NeoForge.EVENT_BUS.register(PressureCookerEvents.class);
    }
}
