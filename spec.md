# Spec：Yuzusoft 新增 mob_armor 生物盔甲编辑物品

## 1. 目标

在 `D:\MC-AI-Coding-Assistant-Tool-main\Yuzusoft`（NeoForge 1.21.1 / ModDevGradle / Java 21）中新增物品 `mob_armor`：

1. 手持该物品右键生物，仅当目标是“玩家已驯服的生物”或 **芳乃、丛雨、乃爱** 时，打开 6 格（主手 / 副手 / 头盔 / 胸甲 / 护腿 / 靴子）装备编辑 GUI。
2. 其他目标不打开 GUI，并提示不可编辑。
3. 新增合成配方：3 金锭 + 3 红石，金锭在合成格 3、5、7，红石在 6、8、9。

## 2. 已确认的设计决策（来自用户）

| 项 | 决策 |
| --- | --- |
| “所有宠物”判定 | **仅原版驯服**：`TamableAnimal#isTame()` 或 `OwnableEntity#getOwner() != null`，不含魅惑契约生物 |
| 指定角色 | `ModEntities.GUARDIAN_TRADER`（朝武芳乃）、`ModEntities.GUARDIAN`（丛雨）、`ModEntities.DUAL_FORM_MOB`（白雪乃爱） |
| 配方摆放 | 第 1 行 `  G`；第 2 行 ` GR`；第 3 行 `GRR`（G=金锭，R=红石） |

## 3. 平台与 API 核实结论

- 平台：NeoForge `21.1.235`，MC `1.21.1`，ModDevGradle `2.0.141`。
- `ServerPlayer#openMenu(MenuProvider, @Nullable Consumer<RegistryFriendlyByteBuf>)` 在 1.21.1 存在（sources jar 第 1147 行），可用于把实体 id 传给客户端。
- `MenuType` 额外数据工厂：`IMenuTypeExtension.create((id, inv, RegistryFriendlyByteBuf) -> ...)`。
- `ItemStack#canEquip(EquipmentSlot, LivingEntity)` 由 NeoForge `IItemStackExtension` 提供（`ArmorSlot#mayPlace` 即调用它）。
- `InventoryMenu.BLOCK_ATLAS` 与 `EMPTY_ARMOR_SLOT_HELMET/CHESTPLATE/LEGGINGS/BOOTS` 可用于空槽图标。
- 复用工程内 `cn.autoforged.yuzusoft.charm.CharmHelper#isPlayerTamed(LivingEntity)` 作为“仅原版驯服”判定。

## 4. 新增文件（5 个）

### 4.1 `src/main/java/cn/autoforged/yuzusoft/item/MobArmorItem.java`

```java
public class MobArmorItem extends Item {
    public MobArmorItem(Properties properties) { super(properties); }

    /** 可编辑目标：原版已驯服生物，或芳乃 / 丛雨 / 乃爱。 */
    public static boolean canEdit(Mob mob) {
        if (CharmHelper.isPlayerTamed(mob)) return true;
        EntityType<?> type = mob.getType();
        return type == ModEntities.GUARDIAN_TRADER.get()
                || type == ModEntities.GUARDIAN.get()
                || type == ModEntities.DUAL_FORM_MOB.get();
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return true; // 手持时不误伤生物
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob mob)) return InteractionResult.PASS;
        if (!canEdit(mob)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.mob_armor.invalid"), true);
            }
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new MobArmorMenu(id, inv, mob),
                            mob.getDisplayName()),
                    buf -> buf.writeVarInt(mob.getId()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.yuzusoft.mob_armor.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
```

### 4.2 `src/main/java/cn/autoforged/yuzusoft/menu/MobArmorInventory.java`

`extends SimpleContainer`，6 格，索引 0–5 映射：

`MAINHAND, OFFHAND, HEAD, CHEST, LEGS, FEET`

- 构造时以 `mob.getItemBySlot(slot)` 初始化内部列表。
- `getItem(int)` 直接读 `mob.getItemBySlot(SLOTS[index])`，保证与实体实际装备同步。
- `setItem(int, ItemStack)`：先 `mob.setItemSlot(SLOTS[index], stack)`（服务端才写），再 `super.setItem(...)`。
- `canPlaceItem(int, ItemStack)`：
  - MAINHAND / OFFHAND → `true`
  - HEAD / CHEST / LEGS / FEET → `stack.canEquip(SLOTS[index], mob)`

### 4.3 `src/main/java/cn/autoforged/yuzusoft/menu/MobArmorMenu.java`

`extends AbstractContainerMenu`，槽位布局完全复刻 MobBattle `ContainerArmor`：

| 菜单槽位 | 容器索引 | 装备槽 | 坐标 |
| --- | --- | --- | --- |
| 0 | 0 | MAINHAND | (80, 17) |
| 1 | 1 | OFFHAND | (80, 35) |
| 2 | 2 | HEAD | (44, 17) |
| 3 | 3 | CHEST | (44, 35) |
| 4 | 4 | LEGS | (116, 17) |
| 5 | 5 | FEET | (116, 35) |

玩家背包：3×9 从 `(8, 66)` 起，间距 18；快捷栏 y = 124。

构造方式：

- 服务端：`MobArmorMenu(int id, Inventory inv, Mob mob)` → `new MobArmorInventory(mob)`。
- 客户端：`MobArmorMenu(int id, Inventory inv, int entityId)` → 客户端使用 `new SimpleContainer(6)` 占位，实体内容由槽位同步包填充；若 `level.getEntity(entityId)` 命中 Mob 则仅保存引用供 `stillValid` 使用。

其余行为：

- `super(ModMenus.MOB_ARMOR.get(), id)`
- 护甲槽使用私有内部类 `Slot`：`mayPlace` 调 `stack.canEquip(type, mob)`（手槽恒 true），护甲槽 `getMaxStackSize() == 1`，并 `setBackground(InventoryMenu.BLOCK_ATLAS, 对应 EMPTY_ARMOR_SLOT_*)`。
- `stillValid(Player)`：服务端 mob 非空且 `mob.isAlive()` 且 `player.distanceToSqr(mob) <= 64*64`。
- `quickMoveStack(Player, int)`：0–5 ↔ 6–41 双向（shift 点击），复用 MobBattle 逻辑。
- `removed(Player)` 不需要额外处理（`MobArmorInventory` 写穿到实体）。

### 4.4 `src/main/java/cn/autoforged/yuzusoft/menu/ModMenus.java`

```java
public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CycloneSwordMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<MobArmorMenu>> MOB_ARMOR =
            MENUS.register("mob_armor",
                    () -> IMenuTypeExtension.create(
                            (id, inv, buf) -> new MobArmorMenu(id, inv, buf.readVarInt())));

    public static void register(IEventBus bus) { MENUS.register(bus); }
}
```

### 4.5 `src/main/java/cn/autoforged/yuzusoft/menu/client/MobArmorScreen.java`

`extends AbstractContainerScreen<MobArmorMenu>`：

- 纹理：`yuzusoft:textures/gui/mob_armor.png`
- `imageWidth = 176`，`imageHeight = 166`
- `renderBg`：`graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight)`
- `renderLabels`：仅居中绘制 `this.title`（`imageWidth/2 - font.width(title)/2`, y=6, 颜色 `4210752`），不绘制玩家背包标签。

## 5. 修改既有文件（6 个）

| 文件 | 改动 |
| --- | --- |
| `cn/autoforged/yuzusoft/CycloneSwordMod.java` | 在注册区追加 `ModMenus.register(modEventBus);` |
| `cn/autoforged/yuzusoft/item/ModItems.java` | 新增 `MOB_ARMOR = registerItem("mob_armor", () -> new MobArmorItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)))` |
| `cn/autoforged/yuzusoft/ui/ModTabs.java` | `CYCLONE_TAB` 的 `displayItems` 中 `output.accept(ModItems.MOB_ARMOR.get());` |
| `cn/autoforged/yuzusoft/datagen/ModItemModelProvider.java` | `basicItem(ModItems.MOB_ARMOR.get());` |
| `cn/autoforged/yuzusoft/datagen/ModRecipeProvider.java` | 新增 3 金锭 + 3 红石有形配方（图案见下） |
| `cn/autoforged/yuzusoft/event/ClientEventHandler.java` | 新增 `@SubscribeEvent registerScreens(RegisterMenuScreensEvent)` → `event.register(ModMenus.MOB_ARMOR.get(), MobArmorScreen::new)`（该类已是 `Dist.CLIENT` + `Bus.MOD`） |

配方代码：

```java
ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOB_ARMOR.get())
        .pattern("  G")
        .pattern(" GR")
        .pattern("GRR")
        .define('G', Items.GOLD_INGOT)
        .define('R', Items.REDSTONE)
        .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
        .unlockedBy("has_redstone", has(Items.REDSTONE))
        .save(recipeOutput);
```

## 6. 资源与本地化

### 6.1 纹理（复制自 MobBattle）

| 源 | 目标 |
| --- | --- |
| `MobBattle-1.21/common/src/main/resources/assets/mobbattle/textures/gui/armor.png` | `Yuzusoft/src/main/resources/assets/yuzusoft/textures/gui/mob_armor.png` |
| `MobBattle-1.21/common/src/main/resources/assets/mobbattle/textures/item/mob_armor.png` | `Yuzusoft/src/main/resources/assets/yuzusoft/textures/item/mob_armor.png` |

### 6.2 语言键

`zh_cn.json`：

```json
"item.yuzusoft.mob_armor": "生物盔甲编辑器",
"item.yuzusoft.mob_armor.tooltip": "右键已驯服的生物或芳乃、丛雨、乃爱，编辑其装备栏",
"message.yuzusoft.mob_armor.invalid": "只能编辑已驯服的生物，或芳乃、丛雨、乃爱"
```

`en_us.json`：

```json
"item.yuzusoft.mob_armor": "Mob Armor Editor",
"item.yuzusoft.mob_armor.tooltip": "Right-click a tamed mob, Yoshino, Murasame or Noa to edit its equipment",
"message.yuzusoft.mob_armor.invalid": "Can only edit tamed mobs, Yoshino, Murasame or Noa"
```

## 7. 不在本次范围内

- 不引入魅惑契约生物判定。
- 不修改 MobBattle 工程任何文件。
- 不新增 `DataComponents` / 网络包。
- 不提供敌对生物装备栏。

## 8. 验收标准

1. 物品注册名 `yuzusoft:mob_armor`，创造栏可见，拥有模型与中英文名称。
2. 右键已驯服的原版动物 / 工程内 TamableAnimal 宠物 → 打开 GUI，6 格显示实体当前装备。
3. 右键芳乃、丛雨、乃爱 → 打开 GUI。
4. 右键未驯服生物 / 非指定实体 → 不打开 GUI，出现 actionbar 提示。
5. GUI 内换装后生物实际装备变化；关闭再打开保持一致；超出距离自动关闭。
6. 合成：2×2 放置 `金锭` 于左上、`金锭` 于右上、`金锭` 于左下、`红石` 于右下附近时，实际按 3×3 图案 `  G /  GR / GRR` 命中配方。

## 9. 验证步骤（需用户确认后执行）

1. `./gradlew compileJava` — 编译通过。
2. `./gradlew runData` — 生成 `src/generated/resources` 下的配方与物品模型 JSON。
3. `./gradlew build` — 产出 jar。
4. 进游戏手动验收（可选由用户自行执行）。

> 依 AGENTS.md：Gradle 运行与构建属高风险操作，须获得用户确认后才执行。
