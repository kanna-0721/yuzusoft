# Checklist：茉地维度 / 传送门 / 茉影龙

> 核对方式：静态检查源码 / 资源文件 + `./gradlew compileJava`。游戏内表现按 `spec.md` 第 10 节由用户验收。

- [x] 维度四件套存在且为合法 JSON：`dimension_type/moli.json`、`dimension/moli.json`、`worldgen/noise_settings/moli.json`、`worldgen/biome/moli.json`
- [x] `noise_settings/moli.json` 的 `default_block` 与 `surface_rule.result_state` 均为 `minecraft:stone_bricks`，并保留 `minecraft:end/sloped_cheese` 与 `legacy_random_source`
- [x] `biome/moli.json` 的 `spawners.monster` 为茉子（10）+ 茉优（5），features 保留 `end_spike`(4) 与 `end_platform`(10)
- [x] `ModBlocks.MOLI_PORTAL` 已注册，且 `BlockEntityType.END_PORTAL` 通过 `addValidBlocks` 登记了该方块
- [x] `MoliPortalBlock` 复用 `TheEndPortalBlockEntity`，`getPortalDestination` 实现「其他维度 → 茉地 (100,49,0)、茉地 → 主世界」
- [x] 破损回程：到达茉地时 `buildReturnPortal` 在 `(102,50..52,-1..1)` 生成返回门
- [x] 手持茉子头右键空框：`HAS_EYE=true` + `MoliSavedData` 记录 + 消耗物品 + `END_PORTAL_FRAME_FILL` 音效
- [x] 12 个框（5×5 去 4 角）齐备时内部 3×3 填充为 `moli_portal`；内部已有传送门时不会重复填充
- [x] 手持茉子头左键有眼框：双端 `setCanceled(true)`，服务端 `HAS_EYE=false` 并按来源掉落茉子头 / 末影之眼，同时清掉传送门内部
- [x] `ModEntities.MOLI_SHADOW_DRAGON` 已注册（`MobCategory.MONSTER`、`fireImmune`、16×8），`EntityAttributeHandler` 复用末影龙属性
- [x] `MoliShadowDragon` override `getType()`，避免区块重载时退化为原版末影龙
- [x] 苦无阶段：`KUNAI_PER_VOLLEY=20`、`KUNAI_INTERVAL_TICKS=8`，从 `this.head` 向最近玩家发射 `ShadowDartEntity`
- [x] `DragonSittingFlamingPhaseMixin` 对茉影龙拦截 `addFreshEntity`（无龙息云）并取消 `doClientTick`（无龙息粒子）
- [x] `MoliBossEvents`：茉影龙撞击目标附加 `0721 II`（200 tick）
- [x] `MoliBossEvents`：茉影龙死亡经验 ×2；`dropCustomDeathLoot` 掉落龙蛋（受 `doMobLoot` 控制）
- [x] 首刷：`PlayerTickEvent.Post` 在茉地首次判定 `bossSpawned`，256 格内无茉影龙时于 `(0.5,70,0.5)` 生成一次
- [x] `ModClientEvents` 注册 `MoliShadowDragonRenderer`；渲染器以 `EntityRenderer<MoliShadowDragon>` 实现并复用原版模型/水晶光束
- [x] `textures/entity/moli_shadow_dragon.png` 存在，且头部正面 UV `(128,46)` 16×16 区域为茉子头贴图
- [x] `ModSpawnPlacements` 在 `yuzusoft:moli` 维度跳过 `canSeeSky`，茉子可自然生成
- [x] `zh_cn.json` / `en_us.json` 含 `entity.yuzusoft.moli_shadow_dragon` 与 `block.yuzusoft.moli_portal`
- [x] `./gradlew compileJava` 通过（无编译错误）
- [x] 临时参考目录 `.tmp_moli_ref` 已清理
