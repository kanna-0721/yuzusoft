# Tasks：茉地维度 / 传送门 / 茉影龙

> 依 AGENTS.md，`compileJava` / `build` 等 Gradle 命令需用户确认后执行；写盘文件按下列顺序落地。

## T1 维度与世界生成数据（4 个 JSON）
- [x] `data/yuzusoft/dimension_type/moli.json`（复制原版 the_end）
- [x] `data/yuzusoft/dimension/moli.json`（noise 生成器 + fixed biome）
- [x] `data/yuzusoft/worldgen/noise_settings/moli.json`（end 设置，end_stone → stone_bricks ×2 处）
- [x] `data/yuzusoft/worldgen/biome/moli.json`（the_end，spawners 改茉子/茉优，features 不变）

## T2 维度常量与存档
- [x] `worldgen/MoliDimension.java`（LEVEL / ARRIVAL_POS / BOSS_SPAWN）
- [x] `worldgen/MoliSavedData.java`（frameHeads + bossSpawned，存于主世界 data storage）

## T3 传送门方块
- [x] `block/custom/MoliPortalBlock.java`（自实现 BaseEntityBlock + Portal：codec、getPortalDestination、buildReturnPortal）
- [x] `block/ModBlocks.java` 注册 `MOLI_PORTAL` + `addValidBlocks` 追加 `BlockEntityType.END_PORTAL`

## T4 传送门交互
- [x] `event/MoliPortalEvents.java`
  - [x] `UseItemOnBlockEvent`（ITEM_BEFORE_BLOCK）：放头 → HAS_EYE + 记录 + 消耗物品 + 尝试激活
  - [x] `PlayerInteractEvent.LeftClickBlock`：双端 cancel，服务端敲头/敲眼并掉落
  - [x] 12 框环校验（5×5 去 4 角）与内部 3×3 填充/清除

## T5 BOSS 实体
- [x] `entity/custom/MoliShadowDragon.java`（getType、血条、苦无 20 发 / 8 tick、茉子音效、龙蛋、死亡清血条）
- [x] `entity/ModEntities.java` 注册 `MOLI_SHADOW_DRAGON`
- [x] `event/EntityAttributeHandler.java` 注册属性

## T6 龙息替换 Mixin
- [x] `mixin/DragonSittingFlamingPhaseMixin.java`（@Redirect addFreshEntity + @Inject doClientTick cancel）
- [x] `yuzusoft.mixins.json` 追加条目

## T7 战斗事件与首刷
- [x] `event/MoliBossEvents.java`
  - [x] `LivingIncomingDamageEvent` → 0721 II
  - [x] `LivingExperienceDropEvent` → 经验 ×2
  - [x] `PlayerTickEvent.Post` → 首次进入生成一次（SavedData 去重）

## T8 渲染与资源
- [x] `entity/client/MoliShadowDragonRenderer.java`（复制原版渲染逻辑，换贴图）
- [x] `entity/client/ModClientEvents.java` 注册渲染器
- [x] `assets/yuzusoft/textures/entity/moli_shadow_dragon.png`（原版 dragon.png + 茉子头正面 @ (128,46)）

## T9 生成规则与本地化
- [x] `worldgen/ModSpawnPlacements.java`：茉地维度跳过 `canSeeSky`
- [x] `lang/zh_cn.json` / `lang/en_us.json`：实体与传送门名

## T10 验证
- [x] `./gradlew compileJava` 通过（3 处编译错误已修复：`properties()` 命名冲突、`dropCustomDeathLoot` 签名）
- [x] 清理临时参考目录 `d:\MC-AI-Coding-Assistant-Tool-main\.tmp_moli_ref`
- [x] 交付用户进游戏按 spec 第 10 节验收
