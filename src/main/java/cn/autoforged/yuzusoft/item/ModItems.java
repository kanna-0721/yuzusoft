package cn.autoforged.yuzusoft.item;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.item.custom.*;
import cn.autoforged.yuzusoft.perfume.PerfumeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CycloneSwordMod.MODID);

    public static final DeferredItem<CycloneSwordItem> CYCLONE_SWORD = registerItem("cyclone_sword",
            () -> new CycloneSwordItem());;

    // ---- 马庭芦花相关 ----
    /** 水晶冰沙：8 饱食度、12 饱和度，30 秒水下呼吸与急迫。 */
    public static final DeferredItem<Item> CRYSTAL_SMOOTHIE = registerItem("crystal_smoothie",
            () -> new Item(new Item.Properties().food(ModFoods.CRYSTAL_SMOOTHIE)));
    /** 三味线：钻石斧级近战武器，右键演奏。 */
    public static final DeferredItem<ShamisenItem> SHAMISEN = registerItem("shamisen",
            () -> new ShamisenItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(721)
                    .rarity(Rarity.RARE)));
    public static final DeferredItem<DeferredSpawnEggItem> MANIWA_ROKA_SPAWN_EGG =
            registerItem("maniwa_roka_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            ModEntities.MANIWA_ROKA, 0xBC7087, 0xAEDAE6, new Item.Properties()));

    /** 生物盔甲编辑器：右键已驯服生物或芳乃 / 丛雨 / 乃爱，打开其装备栏 GUI。 */
    public static final DeferredItem<MobArmorItem> MOB_ARMOR = registerItem("mob_armor",
            () -> new MobArmorItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<OmensBottle0721Item> OMENS_BOTTLE_0721 = ITEMS.register("omen_0721_bottle",
            () -> new OmensBottle0721Item(new Item.Properties().stacksTo(64)));

    public static <T extends Item> DeferredItem<T> registerItem(String name, Supplier<T> itemSupplier) {
        return ITEMS.register(name, itemSupplier);
    }

    /**
     * 仅用于成就图标：模型直接引用原版「生命恢复」效果贴图。
     * 不加入创造模式物品栏，也不参与任何配方。
     */
    public static final DeferredItem<Item> REGENERATION_ICON = registerItem("regeneration_icon",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> GUARDIAN_SPAWN_EGG = registerItem("murasame_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.GUARDIAN, 0x79DF84, 0xB53C26, new Item.Properties()));
    // ---- 幽灵丛雨刷怪蛋：配色沿用丛雨 ----
    public static final DeferredItem<Item> GHOST_MURASAME_SPAWN_EGG = registerItem("ghost_murasame_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.GHOST_MURASAME, 0x79DF84, 0xB53C26, new Item.Properties()));
    // ---- 幽灵丛雨掉落：9 个碎片合成 1 把丛雨丸 ----
    public static final DeferredItem<Item> MURASAME_FRAGMENT = registerItem("murasame_fragment",
            () -> new Item(new Item.Properties()));
    /** 丛雨之星：凋绫掉落，用于合成丛雨信标（对应原版下界之星）。 */
    public static final DeferredItem<Item> MURASAME_STAR = registerItem("murasame_star",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    /** 丛雨信标：功能同原版信标，效果等级 +1、持续时长翻倍。 */
    public static final DeferredItem<BlockItem> MURASAME_BEACON =
            ITEMS.registerSimpleBlockItem(ModBlocks.MURASAME_BEACON);
    public static final DeferredItem<DeferredSpawnEggItem> GUARDIANS_SPAWN_EGG =
            ITEMS.register("tomotake_yoshino_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            () -> ModEntities.GUARDIAN_TRADER.get(),
                            0xFDFCFE,
                            0x85B7E0,
                            new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, ShadowDartItem> SHADOW_DART =
            ITEMS.register("shadow_dart", ShadowDartItem::new);

    public static final DeferredHolder<Item, DeferredSpawnEggItem> SHADOW_ASSASSIN_SPAWN_EGG =
            ITEMS.register("hitachi_mako_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            ModEntities.SHADOW_ASSASSIN::get,
                            0x000000,
                            0x2B6C32,
                            new Item.Properties()));
    public static final DeferredItem<Item> TAMAGOYAKI = ITEMS.register("tamagoyaki",
            () -> new Item(new Item.Properties().food(ModFoods.TAMAGOYAKI)));

    public static final DeferredItem<DetonatorItem> DETONATOR = registerItem("detonator",
            () -> new DetonatorItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<DeferredSpawnEggItem> DETONATOR_MONSTER_SPAWN_EGG = registerItem("ayachi_nene_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.DETONATOR_THROWING_MONSTER, 0xF2F2FA, 0x7B4FA6,
                    new Item.Properties()));
    public static final DeferredHolder<Item, Item> FROST_GUARDIAN_SPAWN_EGG =
            ITEMS.register("inaba_meguru_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            ModEntities.FROST_GUARDIAN,
                            0xFEAD94,
                            0xCB647C,
                            new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final DeferredItem<FrostBarrierCardItem> FROST_BARRIER_CARD = ITEMS.register(
            "frost_barrier_card",
            () -> new FrostBarrierCardItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(10)));

    // ===== 隐身卡片（并入自 mod1007 工程）：右键开关隐身，需 10 级经验并持续消耗经验 =====
    public static final DeferredItem<InvisibilityCardItem> INVISIBILITY_CARD = ITEMS.register(
            "invisibility_card",
            () -> new InvisibilityCardItem(new Item.Properties().stacksTo(1)));
    // 冰霜守卫 V2 刷怪蛋：前景冰蓝 / 背景深青
    public static final DeferredItem<SpawnEggItem> FROST_GUARDIAN_V2_SPAWN_EGG = ITEMS.register(
            "shikibe_mayu_spawn_egg",
            () -> new SpawnEggItem(ModEntities.FROST_GUARDIAN_V2.get(), 0xBACAC9, 0x90C1B8,
                    new Item.Properties().stacksTo(64)));
    public static final DeferredItem<Item> FLOATING_SENTINEL_SPAWN_EGG =
            ITEMS.register("mitsukasa_ayase_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            ModEntities.FLOATING_SENTINEL,
                            0xFDC8D8,
                            0x250D27,
                            new Item.Properties().stacksTo(64)));
    public static final DeferredItem<FloatingSentinelChestplateItem> FLOATING_SENTINEL_CHESTPLATE =
            ITEMS.register("floating_sentinel_chestplate",
                    () -> new FloatingSentinelChestplateItem(
                            ModArmorMaterials.FLOATING_SENTINEL,
                            ArmorItem.Type.CHESTPLATE,
                            new Item.Properties()
                                    .stacksTo(1)
                                    .rarity(Rarity.RARE)
                                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(15))));

    // ---- 起爆器护甲：钻石护甲在锻造台用「起爆器模版 + 起爆器」升级，每件护甲值比钻石多 2 ----
    public static final DeferredItem<DetonatorArmorItem> DETONATOR_HELMET = ITEMS.register("detonator_helmet",
            () -> new DetonatorArmorItem(ModArmorMaterials.DETONATOR, ArmorItem.Type.HELMET,
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.HELMET.getDurability(33))));
    public static final DeferredItem<DetonatorArmorItem> DETONATOR_CHESTPLATE = ITEMS.register("detonator_chestplate",
            () -> new DetonatorArmorItem(ModArmorMaterials.DETONATOR, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.CHESTPLATE.getDurability(33))));
    public static final DeferredItem<DetonatorArmorItem> DETONATOR_LEGGINGS = ITEMS.register("detonator_leggings",
            () -> new DetonatorArmorItem(ModArmorMaterials.DETONATOR, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.LEGGINGS.getDurability(33))));
    public static final DeferredItem<DetonatorArmorItem> DETONATOR_BOOTS = ITEMS.register("detonator_boots",
            () -> new DetonatorArmorItem(ModArmorMaterials.DETONATOR, ArmorItem.Type.BOOTS,
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.BOOTS.getDurability(33))));

    public static final DeferredItem<Item> DUMPLINGS = ITEMS.register("dumplings",
            () -> new Item(new Item.Properties().food(ModFoods.DUMPLINGS)));
    public static final DeferredItem<Item> VILLAGE_GUARDIAN_SPAWN_EGG = ITEMS.register("arihara_nanami_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.VILLAGE_GUARDIAN,
                    0xEBE70E,
                    0xA61E05,
                    new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> TOMOTAKE_KAZUTO_SPAWN_EGG = registerItem("tomotake_kazuto_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.TOMOTAKE_KAZUTO, 0xFDFCFE, 0x85B7E0,
                    new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> EVIL_NANAMI_SPAWN_EGG = ITEMS.register("evil_nanami_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.EVIL_NANAMI,
                    0xEBE70E,
                    0xA61E05,
                    new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> SPRINKLER = registerItem("sprinkler",
            () -> new SprinklerItem(new Item.Properties().stacksTo(1).durability(400)));

    public static final DeferredItem<Item> WATER_BALL = registerItem("water_ball",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SPRINKLER_CREEP_SPAWN_EGG = registerItem("akizuki_kanna_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SPRINKLER_CREEP, 0xFFFFFF, 0x4E0B0B, new Item.Properties()));
    public static final DeferredItem<Item> TAKAMINE_MITSUYU_SPAWN_EGG = registerItem("takamine_mitsuyu_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.TAKAMINE_MITSUYU, 0xFFFFFF, 0x4E0B0B, new Item.Properties()));
    public static final DeferredHolder<Item, GuitarWeaponItem> GUITAR_WEAPON = ITEMS.register("guitar_weapon",
            () -> new GuitarWeaponItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(40)
                    .attributes(createGuitarAttributes())));
    public static final DeferredHolder<Item, GuitarWeaponItem> GUITAR_WEAPON_FIXED = ITEMS.register("guitar_weapon_fixed",
            () -> new GuitarWeaponItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(100)
                    .attributes(createGuitarAttributes())));
    public static final DeferredHolder<Item, SpawnEggItem> GUITAR_MONSTER_SPAWN_EGG = ITEMS.register("harumi_ena_spawn_egg",
            () -> new SpawnEggItem(ModEntities.GUITAR_MONSTER.get(), 0xE972DB, 0xF13954, new Item.Properties()));
    public static final DeferredItem<Item> SLEEPY_SPIRIT_SPAWN_EGG =
            ITEMS.register("futamihara_ririko_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            ModEntities.SLEEPY_SPIRIT,
                            0xB5536D,
                            0xCFC584,
                            new Item.Properties()));
    private static final ChatFormatting TITLE_FORMAT = ChatFormatting.GRAY;
    private static final ChatFormatting DESCRIPTION_FORMAT = ChatFormatting.BLUE;
    private static final Component UPGRADE_TITLE = Component.translatable(
                    Util.makeDescriptionId("upgrade", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "guitar_upgrade"))
            )
            .withStyle(TITLE_FORMAT);
    private static final Component APPLIES_TO = Component.translatable(
                    Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.guitar_upgrade.applies_to"))
            )
            .withStyle(DESCRIPTION_FORMAT);
    private static final Component INGREDIENTS = Component.translatable(
                    Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.guitar_upgrade.ingredients"))
            )
            .withStyle(DESCRIPTION_FORMAT);
    private static final Component BASE_SLOT_DESC = Component.translatable(
            Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.guitar_upgrade.base_slot_description"))
    );
    private static final Component ADDITIONS_SLOT_DESC = Component.translatable(
            Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.guitar_upgrade.additions_slot_description"))
    );
    private static final ResourceLocation EMPTY_SLOT_GUITAR_BASE = ResourceLocation.withDefaultNamespace("item/empty_slot_emerald");
    private static final ResourceLocation EMPTY_SLOT_GUITAR_MATERIAL = ResourceLocation.withDefaultNamespace("item/empty_slot_amethyst_shard");

    private static List<ResourceLocation> createBaseIconList() {
        return List.of(EMPTY_SLOT_GUITAR_BASE);
    }

    private static List<ResourceLocation> createAdditionIconList() {
        return List.of(EMPTY_SLOT_GUITAR_MATERIAL);
    }

    public static final DeferredItem<SmithingTemplateItem> GUITAR_UPGRADE_TEMPLATE = registerItem("guitar_upgrade_template",
            () -> new SmithingTemplateItem(
                    APPLIES_TO,
                    INGREDIENTS,
                    UPGRADE_TITLE,
                    BASE_SLOT_DESC,
                    ADDITIONS_SLOT_DESC,
                    createBaseIconList(),
                    createAdditionIconList()
            ));

    // ---- 起爆器护甲锻造模版：钻石护甲 + 起爆器 → 起爆器护甲 ----
    private static final Component DETONATOR_UPGRADE_TITLE = Component.translatable(
                    Util.makeDescriptionId("upgrade", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "detonator_upgrade"))
            )
            .withStyle(TITLE_FORMAT);
    private static final Component DETONATOR_APPLIES_TO = Component.translatable(
                    Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.detonator_upgrade.applies_to"))
            )
            .withStyle(DESCRIPTION_FORMAT);
    private static final Component DETONATOR_INGREDIENTS = Component.translatable(
                    Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.detonator_upgrade.ingredients"))
            )
            .withStyle(DESCRIPTION_FORMAT);
    private static final Component DETONATOR_BASE_SLOT_DESC = Component.translatable(
            Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.detonator_upgrade.base_slot_description"))
    );
    private static final Component DETONATOR_ADDITIONS_SLOT_DESC = Component.translatable(
            Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "smithing_template.detonator_upgrade.additions_slot_description"))
    );
    private static final ResourceLocation EMPTY_SLOT_ARMOR_HELMET = ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet");
    private static final ResourceLocation EMPTY_SLOT_ARMOR_CHESTPLATE = ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate");
    private static final ResourceLocation EMPTY_SLOT_ARMOR_LEGGINGS = ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings");
    private static final ResourceLocation EMPTY_SLOT_ARMOR_BOOTS = ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots");
    private static final ResourceLocation EMPTY_SLOT_DETONATOR = ResourceLocation.withDefaultNamespace("item/empty_slot_ingot");

    public static final DeferredItem<SmithingTemplateItem> DETONATOR_UPGRADE_TEMPLATE = registerItem("detonator_upgrade_template",
            () -> new SmithingTemplateItem(
                    DETONATOR_APPLIES_TO,
                    DETONATOR_INGREDIENTS,
                    DETONATOR_UPGRADE_TITLE,
                    DETONATOR_BASE_SLOT_DESC,
                    DETONATOR_ADDITIONS_SLOT_DESC,
                    List.of(EMPTY_SLOT_ARMOR_HELMET, EMPTY_SLOT_ARMOR_CHESTPLATE,
                            EMPTY_SLOT_ARMOR_LEGGINGS, EMPTY_SLOT_ARMOR_BOOTS),
                    List.of(EMPTY_SLOT_DETONATOR)
            ));

    private static ItemAttributeModifiers createGuitarAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 5.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.0,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }
    public static final DeferredItem<Item> FLASHBANG = ITEMS.register("flashbang",
            () -> new FlashbangItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> FLASHBANG_MONSTER_SPAWN_EGG = ITEMS.register("nabari_anju_spawn_egg",
            () -> new SpawnEggItem(ModEntities.FLASHBANG_MONSTER.get(), 0x702AAA, 0xCC8800, new Item.Properties()));
    public static final DeferredItem<StunHammerItem> STUN_HAMMER = registerItem("stun_hammer",
            () -> new StunHammerItem(StunHammerItem.HAMMER_TIER, new Item.Properties()
                    .stacksTo(1)
                    .durability(500)
                    .attributes(SwordItem.createAttributes(StunHammerItem.HAMMER_TIER, 9, -3.4F))));

    public static final DeferredItem<DeferredSpawnEggItem> HAMMER_WIELDER_SPAWN_EGG = registerItem("shiiba_tsumugi_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.HAMMER_WIELDER, 0xA88991, 0x76CDDB, new Item.Properties()));

    public static final DeferredItem<BloodPackItem> BLOOD_PACK_BASIC = registerItem("blood_pack_basic",
            () -> new BloodPackItem(
                    new Item.Properties()
                            .food(ModFoods.BLOOD_PACK_BASIC)
                            .stacksTo(1),
                    0.1f,
                    20,
                    3600));

    public static final DeferredItem<BloodPackItem> BLOOD_PACK_MID = registerItem("blood_pack_mid",
            () -> new BloodPackItem(
                    new Item.Properties()
                            .food(ModFoods.BLOOD_PACK_MID)
                            .stacksTo(1),
                    0.15f,
                    40,
                    3600));

    public static final DeferredItem<BloodPackItem> BLOOD_PACK_HIGH = registerItem("blood_pack_high",
            () -> new BloodPackItem(
                    new Item.Properties()
                            .food(ModFoods.BLOOD_PACK_HIGH)
                            .stacksTo(1),
                    0.2f,
                    80,
                    3600));

    public static final DeferredItem<Item> BLOOD_PACK_TEMPLATE = registerItem("blood_pack_template",
            () -> new Item(new Item.Properties()
                    .stacksTo(64)
                    .rarity(Rarity.RARE)));

    public static final DeferredItem<Item> BLOOD_SUCKER_SPAWN_EGG = registerItem("yarai_miu_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.BLOOD_SUCKER_ZOMBIE,
                    0xE85159,
                    0xD59350,
                    new Item.Properties()));

    public static final DeferredItem<Item> CAT_0721_SPAWN_EGG = registerItem("mikado_takanori_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.CAT_0721,
                    0x9FB6C9,
                    0xF5F2EC,
                    new Item.Properties()));

    public static final DeferredItem<Item> DUAL_FORM_MOB_SPAWN_EGG = registerItem("shirayuki_noa_spawn_egg",
            () -> new NoaSpawnEggItem(
                    ModEntities.DUAL_FORM_MOB,
                    0xFFF8D9,
                    0x7DC0EB,
                    new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> HUMANOID_CREATURE_SPAWN_EGG = registerItem("tanikaze_amane_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.HUMANOID_CREATURE,
                    0xF283E2,
                    0x4ED95E,
                    new Item.Properties()));

    public static final DeferredItem<Item> SUZUNE_SPAWN_EGG = registerItem("shioyama_suzune_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.SUZUNE,
                    0xE2AABC,
                    0xB6D6EB,
                    new Item.Properties()));
    public static final DeferredItem<BlockItem> SUZUNE_ALARM_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.SUZUNE_ALARM);

    // ===== 星河辉耶与火焰法杖 =====
    /** 火焰法杖：1000 点耐久，右键点火 / 左键火球 / 潜行右键主世界⇄下界。 */
    public static final DeferredHolder<Item, FireStaffItem> FIRE_STAFF = ITEMS.register("fire_staff",
            () -> new FireStaffItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(1000)
                    .rarity(Rarity.RARE)));
    public static final DeferredItem<DeferredSpawnEggItem> HOSHIKAWA_KAGUYA_SPAWN_EGG =
            registerItem("hoshikawa_kaguya_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.HOSHIKAWA_KAGUYA, 0x39333A, 0x882F69,
                            new Item.Properties()));

    // ===== 假屋和奏 =====
    public static final DeferredItem<DeferredSpawnEggItem> KARIYA_WAKANA_SPAWN_EGG =
            registerItem("kariya_wakana_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.KARIYA_WAKANA, 0xFEFDD9, 0xACC576,
                            new Item.Properties()));

    // ===== 三角钢琴（并入自 PianoNeoForge 工程）=====
    public static final DeferredItem<BlockItem> GRAND_PIANO = ITEMS.registerSimpleBlockItem(ModBlocks.GRAND_PIANO);

    /** 岛越月望刷怪蛋：深靛发色 + 裙装高光两色。 */
    public static final DeferredItem<DeferredSpawnEggItem> SHIMAGOE_TSUKUMI_SPAWN_EGG =
            ITEMS.register("shimagoe_tsukumi_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SHIMAGOE_TSUKUMI, 0xFEEC80, 0xAAD0E5, new Item.Properties()));

    /** 全部生物头颅物品（与 {@link ModBlocks#HEADS} 一一对应）。 */
    public static final Map<MobSkullType, DeferredItem<BlockItem>> HEAD_ITEMS =
            Collections.unmodifiableMap(createHeadItems());

    private static Map<MobSkullType, DeferredItem<BlockItem>> createHeadItems() {
        Map<MobSkullType, DeferredItem<BlockItem>> items = new EnumMap<>(MobSkullType.class);
        for (MobSkullType type : MobSkullType.values()) {
            items.put(type, ITEMS.registerSimpleBlockItem(ModBlocks.head(type)));
        }
        return items;
    }

    /** 按骷髅类型取对应的头颅物品。 */
    public static DeferredItem<BlockItem> headItem(MobSkullType type) {
        return HEAD_ITEMS.get(type);
    }

    public static final DeferredItem<Item> DIAMOND_GUARDIAN_SPAWN_EGG = registerItem("kohibari_kurumi_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.DIAMOND_GUARDIAN,
                    0x5DECF5,
                    0x2F3B46,
                    new Item.Properties()));

    public static final DeferredItem<WaterSpiritUmbrellaItem> WATER_SPIRIT_UMBRELLA =
            ITEMS.register("water_spirit_umbrella",
                    () -> new WaterSpiritUmbrellaItem(new Item.Properties().stacksTo(1).durability(120)));
    public static final DeferredItem<Item> WATER_SPIRIT_SPAWN_EGG = registerItem("nijouin_hazuki_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.WATER_SPIRIT,
                    0x52484E,
                    0x3F3861,
                    new Item.Properties()));

    // ===== 变身法杖（并入自 mod_92152f0a 工程）=====
    public static final DeferredItem<TransformationWandItem> TRANSFORMATION_WAND =
            ITEMS.register("transformation_wand",
                    () -> new TransformationWandItem(new Item.Properties().stacksTo(1).durability(1500)));

    /**
     * 无头身体物品：原版剪刀剪头后生物留下的冻结躯体，空手挖掘掉落该物品
     * （携带来源生物完整 NBT）；右键 2 格高空间还原为冻结的真实生物实体。
     */
    public static final DeferredItem<DecapitatedBodyItem> DECAPITATED_BODY = ITEMS.register("decapitated_body",
            () -> new DecapitatedBodyItem(new Item.Properties().stacksTo(1)));
    

    /** 小希唱片机歌曲数据包键：data/yuzusoft/jukebox_song/xiaoxi_theme.json。 */
    public static final ResourceKey<JukeboxSong> XIAOXI_THEME_SONG =
            ResourceKey.create(Registries.JUKEBOX_SONG,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "xiaoxi_theme"));

    /** 恐惧护符：放在背包里就会让小希的每一次攻击有概率吓退怪物。 */
    public static final DeferredItem<FearAmuletItem> FEAR_AMULET = ITEMS.register("fear_amulet",
            () -> new FearAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** 猫毛：击败御帝贵纪（cat_0721）有 30% 概率掉落，9 个可合成 1 个恐惧护符。 */
    public static final DeferredItem<Item> CAT_FUR = registerItem("cat_fur",
            () -> new Item(new Item.Properties()));

    /** 香水（kiss 工程并入）：右键生物亲吻，目标获得魅惑；耐久 50 次。 */
    public static final DeferredItem<PerfumeItem> PERFUME = registerItem("perfume",
            () -> new PerfumeItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(50)
                    .rarity(Rarity.RARE)));

    public static final DeferredItem<Item> XIAOXI_SPAWN_EGG = ITEMS.register("xiaoxi_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.XIAOXI, 0xECA17B, 0x4E476F, new Item.Properties()));

    public static final DeferredItem<Item> TOGAKUSHI_TOUKO_SPAWN_EGG = ITEMS.register("togakushi_touko_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.TOGAKUSHI_TOUKO, 0x665C5F, 0xD8BD69, new Item.Properties()));

    public static final DeferredItem<Item> XIAOXI_DISC = ITEMS.register("xiaoxi_disc",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
                    .component(DataComponents.JUKEBOX_PLAYABLE,
                            new JukeboxPlayable(new EitherHolder<>(XIAOXI_THEME_SONG), true))));

    public static final DeferredItem<DrumItem> DRUM = registerItem("drum",
            () -> new DrumItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> DRUMMER_SPAWN_EGG = registerItem("drummer_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.DRUMMER, 0x8A5A2B, 0x3F7A3F, new Item.Properties()));

    // ---- 高楯欧丽叶与高压锅 ----
    /** 高压锅方块物品（物品永远排在刷怪蛋之前）。 */
    public static final DeferredItem<BlockItem> PRESSURE_COOKER = registerItem("pressure_cooker",
            () -> new BlockItem(ModBlocks.PRESSURE_COOKER.get(), new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> TAKADATE_ORIE_SPAWN_EGG =
            registerItem("takadate_orie_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.TAKADATE_ORIE, 0x99CBB1, 0xB763B8,
                            new Item.Properties()));

    // ===== 鞍马小春 / 鞍马玄十郎 =====
    /** 仙贝：小春投喂的食物，8 饱食 + 12 饱和，食用后近战攻击力永久 +0.1。 */
    public static final DeferredItem<SenbeiItem> SENBEI = registerItem("senbei",
            () -> new SenbeiItem(new Item.Properties().food(ModFoods.SENBEI)));
    public static final DeferredItem<DeferredSpawnEggItem> KURAMA_KOHARU_SPAWN_EGG =
            registerItem("kurama_koharu_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.KURAMA_KOHARU, 0xF0A6BC, 0xE88A4F,
                            new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> KURAMA_GENJURO_SPAWN_EGG =
            registerItem("kurama_genjuro_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.KURAMA_GENJURO, 0xD8D8DE, 0x7A7A57,
                            new Item.Properties()));

    // ===== 茶园那优花 =====
    /** 茶园那优花刷怪蛋：米金色发色 + 柠檬黄点缀。 */
    public static final DeferredItem<DeferredSpawnEggItem> CHAZONO_NAYUKA_SPAWN_EGG =
            registerItem("chazono_nayuka_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.CHAZONO_NAYUKA, 0xCCB4EA, 0xE5C487,
                            new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
