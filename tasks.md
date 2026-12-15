# Tasks：mob_armor 生物盔甲编辑物品

## 前置

- [x] 用户批准本 spec 与 tasks。

## 实现任务

1. **新建物品类**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/item/MobArmorItem.java`
   - 内容：`canEdit(Mob)`（`CharmHelper.isPlayerTamed` 或三种指定实体类型）、`onLeftClickEntity` 拦截、`interactLivingEntity` 打开菜单、tooltip。
   - [x] 完成（编译通过）

2. **新建装备容器**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/menu/MobArmorInventory.java`
   - 内容：6 格 `SimpleContainer`，索引 0–5 → MAINHAND/OFFHAND/HEAD/CHEST/LEGS/FEET；读写穿到 `Mob#getItemBySlot/setItemSlot`；`canPlaceItem` 使用 `stack.canEquip`。
   - [x] 完成（编译通过）

3. **新建菜单**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/menu/MobArmorMenu.java`
   - 内容：槽位坐标见 spec §4.3；护甲槽空图标；`stillValid` 64 格距离；`quickMoveStack` 0–5 ↔ 6–41。
   - [x] 完成（编译通过）

4. **新建菜单注册**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/menu/ModMenus.java`
   - 内容：`DeferredRegister<MenuType<?>>` + `IMenuTypeExtension.create` 读取 `readVarInt` + `register(IEventBus)`。
   - [x] 完成（编译通过）

5. **新建界面**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/menu/client/MobArmorScreen.java`
   - 内容：176×166 blit `textures/gui/mob_armor.png`，居中标题。
   - [x] 完成（编译通过）

6. **主类注册**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/CycloneSwordMod.java`
   - 改动：追加 `ModMenus.register(modEventBus);`
   - [x] 完成

7. **物品注册与创造栏**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/item/ModItems.java`、`src/main/java/cn/autoforged/yuzusoft/ui/ModTabs.java`
   - 改动：新增 `MOB_ARMOR`；创造栏 `output.accept`。
   - [x] 完成

8. **数据生成**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/datagen/ModItemModelProvider.java`、`src/main/java/cn/autoforged/yuzusoft/datagen/ModRecipeProvider.java`
   - 改动：`basicItem(MOB_ARMOR)`；配方 `  G /  GR / GRR`。
   - [x] 完成（已生成 recipe / model JSON）

9. **客户端界面注册**
   - 文件：`src/main/java/cn/autoforged/yuzusoft/event/ClientEventHandler.java`
   - 改动：新增 `RegisterMenuScreensEvent` 订阅，注册 `MobArmorScreen`。
   - [x] 完成

10. **资源**
    - 复制 `armor.png` → `assets/yuzusoft/textures/gui/mob_armor.png`
    - 复制 `textures/item/mob_armor.png` → `assets/yuzusoft/textures/item/mob_armor.png`
    - 修改 `zh_cn.json` / `en_us.json` 增加 3 个键。
    - [x] 完成

## 验证任务

11. `./gradlew compileJava` — [x] BUILD SUCCESSFUL
12. `./gradlew runData` — [x] 成功，已生成配方与模型 JSON
13. `./gradlew build` — [x] BUILD SUCCESSFUL

## 人工验收（需进游戏执行）

- [ ] 创造栏可见 `生物盔甲编辑器`
- [ ] 已驯服动物右键开 GUI
- [ ] 芳乃 / 丛雨 / 乃爱右键开 GUI
- [ ] 未授权目标提示且不开 GUI
- [ ] 换装实际生效
- [ ] 3 金锭 + 3 红石按指定位置可合成

## 追加需求：死亡后装备全掉落

- 文件：`src/main/java/cn/autoforged/yuzusoft/menu/MobArmorInventory.java`
- 改动：`setItem` 服务端写入装备时调用 `mob.setDropChance(slot, 1.0F)`；掉率写入实体 NBT，重登后仍生效。
- [x] 完成（`compileJava` 通过）

## 追加需求：芳乃手槽只读

- 文件：`src/main/java/cn/autoforged/yuzusoft/menu/MobArmorMenu.java`
- 改动：按 `ModEntities.GUARDIAN_TRADER` 识别芳乃，主手 / 副手槽 `mayPlace` 与 `mayPickup` 均返回 false，Shift 点击同样被拦截；4 个盔甲槽保持可编辑。
- [x] 完成（`compileJava` 通过）

## 追加修复：天音切形态保留装备

- 文件：`entity/custom/HumanoidCreatureEntity.java`、`entity/custom/WeiziEntity.java`
- 改动：新增 `copyEquipmentTo(Mob)`，切换形态时把 6 个装备槽与掉率复制到新实体（天音 → 维滋、维滋 → 天音双向）。
- [x] 完成（`compileJava` 通过）

## 追加修复：装备死亡必掉

- 文件：`menu/MobArmorInventory.java`
- 原因：原版 `Mob#dropCustomDeathLoot` 只有 `chance > 1.0` 才忽略 `recentlyHit`；1.0 仅在被玩家击杀时掉落。
- 改动：掉率改为 `2.0F`（无条件必掉，且不随机扣耐久）。
- [x] 完成（`compileJava` 通过）

## 追加修复：凋绫战斗时一只幽灵都不召唤

- 文件：`entity/custom/DiaoLingEntity.java`
- 已排除的猜想：
  - `enableNaturalSpawns` 实测为 `true`，不被 `NaturalSpawnGate` 取消；
  - 地表高度图 `Level#getHeight` 返回的是地表上方第一格空气，正常地表不会被「实心方块」卡掉；
  - 不死期只有 220 tick（约 11 秒），不足以覆盖 2 分钟。
- 真正的问题：
  1. 9 只上限统计了 32 格内**所有**幽灵丛雨（含自然生成），自然幽灵占满名额后 `summonGhosts` 直接 return，一只都不刷；
  2. 取样只用世界地表高度图，凋绫飞在高空 / 有顶棚 / 洞穴战斗时，落脚点落在远处地表（不可见）或干脆取不到；且原判定要求当前格严格 `isAir()`，高草 / 雪层会把大量可站位置判非法。
- 改动：
  - 召唤物打上 `DiaoLingSummoned` 标记，上限只统计带标记的召唤物；
  - `findSummonPos` 改为以凋绫自身高度为基准的 3D 取样（水平 3~8 格、向下最多 12 格），抽成 `isValidSummonPos` / `isFreeSpace`（下方 `isFaceSturdy(UP)`，当前与上方无碰撞体、无流体）；
  - 原高度图版本改名 `findSurfaceSummonPos` 作为兜底。
- [x] 完成（`compileJava` 通过）

## 追加修复：凋绫血量过半后光灵箭无效

- 文件：`entity/custom/DiaoLingEntity.java`
- 原因：原版 `WitherBoss#hurt` 在 `isPowered()`（血量 ≤ 一半）时，会把直接实体为 `AbstractArrow` / `WindCharge` 的伤害源直接返回 false（弹箭）；光灵箭（`SpectralArrow`、发光药水箭）都属于 `AbstractArrow`。
- 改动：光灵箭分支在 `isArrowDeflected(source)` 为 true 时，构造 `new DamageSource(source.typeHolder(), source.getEntity(), source.getEntity())`（直接实体换成攻击者）再走 `super.hurt(effective, amount * 2.0F)`，绕过弹箭判定；血量一半以上行为不变。
- 说明：不受影响的部分仍按原版——召唤动画不死期（约 11 秒）内依旧免伤，亮度 ≤ 12 的非光灵箭伤害依旧免疫。
- [x] 完成（`compileJava` 通过）

# Tasks：丛雨之星 / 丛雨信标

## 需求（用户 b.txt + 确认）

- [x] 凋绫掉落改为「丛雨之星」（替换原掉落：不再掉满附魔丛雨丸，也不再掉原版下界之星）。
- [x] 用丛雨之星合成「丛雨信标」，配方与原版信标一致（玻璃 GGG / GSG / 黑曜石 OOO，S 换成丛雨之星）。
- [x] 丛雨信标功能同原版信标，但效果等级 +1、持续时长翻倍。
- [x] 贴图：丛雨之星 = 下界之星白色部分染浅绿；丛雨信标 = 信标蓝色部分染浅绿。

## 实现

### 物品与方块

- `item/ModItems.java`：新增 `MURASAME_STAR`（`Rarity.EPIC` + 防火）、`MURASAME_BEACON`（`registerSimpleBlockItem`）。
- `block/ModBlocks.java`：新增 `MURASAME_BEACON`（`Properties.ofFullCopy(Blocks.BEACON)`）；新增 `BLOCK_ENTITIES` 注册器与独立 `MURASAME_BEACON_ENTITY`（`BlockEntityType.Builder.of(MurasameBeaconBlockEntity::new, MURASAME_BEACON)`）。
  - 不能复用原版 `BlockEntityType.BEACON`：区块从 NBT 加载走 `BlockEntityType.create()` 的原版工厂，会退化成普通 `BeaconBlockEntity`，等级 / 强化效果逻辑全部丢失。因此已删除原先的 `event.modify(BlockEntityType.BEACON, ...)`。
- `block/custom/MurasameBeaconBlock.java`：继承 `BeaconBlock`，`newBlockEntity` 返回自定义 BE，`getTicker` 走 `createTickerHelper(..., ModBlocks.MURASAME_BEACON_ENTITY.get(), MurasameBeaconBlockEntity::tick)`。
- `event/ClientEventHandler.java`：`registerBlockEntityRenderer(ModBlocks.MURASAME_BEACON_ENTITY.get(), BeaconRenderer::new)`，复用原版波束渲染。
- `block/custom/MurasameBeaconBlockEntity.java`：原版 `applyEffects` / 字段均为 private/包私有，子类无法复用，因此整体重写 tick；波束段用 `BeamSection` 薄子类转发 protected 的 `increaseHeight()`。
  - 效果：`amplifier + 1`（界面力量 I → 实际 II；满级双效果 II → III）；
  - 时长：`(9 + 等级*2) * 20 * 2`。
  - NBT 用 `MurasameLevels/MurasamePrimary/MurasameSecondary`，并 `super.save/load` 保留 CustomName / Lock。
  - 重写 `getType()` 返回 `MURASAME_BEACON_ENTITY`，存档重载后仍按本类工厂重建。
- `menu/MurasameBeaconMenu.java`：继承 `BeaconMenu`，仅把 `stillValid` 的方块从 `Blocks.BEACON` 换成丛雨信标。
  - 服务端 `openMenu` 会按菜单自身的 `getType()` 发包；`BeaconMenu` 构造时固定 `MenuType.BEACON`，因此客户端收到的是原版信标菜单 + 原版 `BeaconScreen`，无需额外注册自定义菜单/界面；服务端仍用本子类做 `stillValid` 与 `updateEffects`（`instanceof BeaconMenu` 判定成立）。

### 数据与资源

- `datagen/ModRecipeProvider.java`：新增信标配方（`GGG/GSG/OOO`）。
- `datagen/ModBlockLootTableProvider.java`：`dropSelf(MURASAME_BEACON)`。
- `datagen/ModBlockTagProvider.java`：加入 `#minecraft:mineable/pickaxe`。
- `datagen/ModItemModelProvider.java`：`basicItem(murasame_star)`；信标物品模型 parent 指向方块模型。
- 手写资源：`blockstates/murasame_beacon.json`、`models/block/murasame_beacon.json`（parent `minecraft:block/beacon`，覆盖 `beacon` 纹理，并加 `"render_type": "minecraft:cutout"`）。
  - 必须显式声明 cutout：`Blocks.BEACON` 的 cutout 渲染来自原版 `ItemBlockRenderTypes` 里按方块实例登记的映射，自定义方块不在表内 → 默认 `solid`，玻璃外壳 alpha 被丢弃（原版 `glass.png` 透明区 RGB=128 灰）会盖住内部绿色核心，看起来就是灰色方块。
- 贴图：从 `client-extra` jar 取原版 `nether_star.png` / `beacon.png`，逐像素按亮度映射为浅绿（`R=lum*0.565, G=lum*0.933, B=lum*0.565`，白色 → `#90EE90`），保留 alpha；输出 `textures/item/murasame_star.png`、`textures/block/murasame_beacon.png`。
- 语言：`zh_cn` / `en_us` 加「丛雨之星 / 丛雨信标」。

- [x] `compileJava` 通过（含独立 BE 类型 + `getType()` 重写 + 波束渲染注册）；`runData` 成功生成配方、战利品表、方块标签与物品模型。

## 游戏内验证点

- 凋绫死亡只掉一颗丛雨之星（无剑、无下界之星）。
- 丛雨之星 = 原版信标配方（星替换）。
- 需要原版信标底座金字塔（铁/金/钻石/绿宝石/下界合金块），第 4 层双效果可到 III。
- 界面选力量 I → 实际力量 II；效果剩余时长约为同等级原版信标的 2 倍。

