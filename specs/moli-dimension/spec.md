# Spec：茉地维度 / 茉地传送门 / BOSS 茉影龙

工程：`D:\MC-AI-Coding-Assistant-Tool-main\Yuzusoft`
平台：NeoForge `21.1.235` / MC `1.21.1` / Mojang mappings / ModDevGradle / Java 21
mod id：`yuzusoft`，包名 `cn.autoforged.yuzusoft`

## 1. 需求（用户已确认）

1. 新维度「茉地」：地形大体与原版末地一致，末地石换成**石砖**，茉子（`yuzusoft:hitachi_mako`）替换末影人，茉优（`yuzusoft:shikibe_mayu`）替换潜影贝。
2. 传送门：在末地传送门框上放满 **12 个茉子的头** 即可进入茉地；若框上有末影之眼，手持茉子的头**左键**可打下末影之眼，使传送门恢复原版状态。
3. BOSS「茉影龙」：末影龙变种，头部贴图换成茉子头；行为大体同原版；**不再吐龙息**，改为向玩家发射 **20 个苦无**（每 0.4s 一个）；撞击伤害附加 `0721 II`；掉落**末影龙蛋**，经验 **2 倍**；音效复用茉子。
4. 茉影龙在**首次进入茉地时自动在中央岛生成一次**，击败后不再刷新。

已确认的实现取向：复制原版末地生成器；继承 `EnderDragon` + Mixin 替换龙息；首次进入自动生成一次。

## 2. API 核实结论（来自 `neoforge-21.1.235-sources.jar` 与 `client-extra` jar）

| 事实 | 结论 |
| --- | --- |
| `EnderDragon` 构造 | `public EnderDragon(EntityType<? extends EnderDragon> entityType, Level level)`，但内部硬编码 `super(EntityType.ENDER_DRAGON, level)` → **必须 override `getType()`** 返回自定义 `EntityType`，否则存档重载会变回原版龙 |
| `EnderDragon#aiStep` | `dragonFight == null` 时安全；非末地维度 `ServerLevel#getDragonFight()` 返回 null |
| 龙息 | `DragonSittingFlamingPhase#doServerTick`：`flameTicks == 10` 时 `new AreaEffectCloud(...)` 并 `level().addFreshEntity(this.flame)`；`doClientTick` 产生 `DRAGON_BREATH` 粒子 |
| `EnderDragon#tickDeath` | 经验在 `dragonDeathTime > 150` 与 `== 200` 两次通过 `EventHooks.getExperienceDrop` 发放（无 fight 时 `i = 500`，合计 140）；龙蛋原本由 `EndDragonFight#setDragonKilled` 放置 |
| 撞击伤害 | `EnderDragon#knockBack` 对 `LivingEntity` 使用 `damageSources().mobAttack(this)` 造成 5.0；`hurt(List)` 造成 10.0 |
| `EndPortalBlock` | `public EndPortalBlock(Properties)`；`getPortalDestination(ServerLevel, Entity, BlockPos)` 可覆写；`newBlockEntity` 返回 `TheEndPortalBlockEntity`（复用 `BlockEntityType.END_PORTAL`） |
| `EndPortalFrameBlock` | 只有 `FACING` + `HAS_EYE`，**没有方块实体**，无法存头颅 → 用 `HAS_EYE` 视觉 + `SavedData` 记录头颅位置 |
| 传送门环几何 | 12 个框：5×5 外框去掉 4 个角，内部 3×3 为空；`EndDragonFight` 用 5 行 aisle 校验，本方自行按坐标校验 |
| `UseItemOnBlockEvent` | `implements ICancellableEvent`；`cancelWithResult(ItemInteractionResult)`；`getUsePhase()` 含 `ITEM_BEFORE_BLOCK / BLOCK / ITEM_AFTER_BLOCK` |
| `PlayerInteractEvent.LeftClickBlock` | `setCanceled(true)` 会把 `useBlock/useItem` 置为 `FALSE`（阻止挖掘）；创造模式这两个开关无效，**必须双端 cancel** |
| `SavedData` | `abstract CompoundTag save(CompoundTag, HolderLookup.Provider)`；`SavedData.Factory<T>(Supplier<T>, BiFunction<CompoundTag, Provider, T>)`；`DimensionDataStorage#computeIfAbsent` |
| `ServerLevel.END_SPAWN_POINT` | `new BlockPos(100, 50, 0)` |
| `EndPlatformFeature.createEndPlatform(ServerLevelAccessor, BlockPos pos, boolean dropBlocks)` | 在 `pos` 周围 -2..2 生成 5×5，`pos.y-1` 为黑曜石、`pos.y..pos.y+2` 为空气 |
| 末地柱 | `minecraft:end_spike` 放置特性 = `placement: [biome]` + `spikes: []`，空配置时按世界种子生成 **10 根黑曜石柱 + 末影水晶**；`minecraft:end_platform` 用 `fixed_placement` 在 `(100, 49, 0)` 生成到访平台 → **只要 biome 保留这两个特性即可，无需手写柱体代码** |
| 原版贴图 | `assets/minecraft/textures/entity/enderdragon/dragon.png`；头部正面 UV `(128, 46) 16×16`（`texOffs 112,30` + 北面偏移） |

## 3. 维度与世界生成（4 个数据文件）

### 3.1 `src/main/resources/data/yuzusoft/dimension_type/moli.json`

原样复制原版 `minecraft:the_end` 的 dimension_type（`height 256 / min_y 0 / effects minecraft:the_end / has_skylight false / fixed_time 6000 / has_raids true / infiniburn #minecraft:infiniburn_end`）。

### 3.2 `src/main/resources/data/yuzusoft/dimension/moli.json`

```json
{
  "type": "yuzusoft:moli",
  "generator": {
    "type": "minecraft:noise",
    "settings": "yuzusoft:moli",
    "biome_source": {
      "type": "minecraft:fixed",
      "biome": "yuzusoft:moli"
    }
  }
}
```

### 3.3 `src/main/resources/data/yuzusoft/worldgen/noise_settings/moli.json`

复制原版 `minecraft:end` 的 noise_settings（`legacy_random_source: true`、`noise_router` 含 `minecraft:end/sloped_cheese`、`spawn_target: []`），仅两处替换：

- `default_block` → `{"Name": "minecraft:stone_bricks"}`
- `surface_rule.result_state` → `{"Name": "minecraft:stone_bricks"}`

### 3.4 `src/main/resources/data/yuzusoft/worldgen/biome/moli.json`

复制原版 `minecraft:the_end`，改动仅一处：

```json
"spawners": {
  "ambient": [], "axolotls": [], "creature": [], "misc": [],
  "monster": [
    {"type": "yuzusoft:hitachi_mako", "weight": 10, "minCount": 1, "maxCount": 2},
    {"type": "yuzusoft:shikibe_mayu", "weight": 5,  "minCount": 1, "maxCount": 1}
  ],
  "underground_water_creature": [], "water_ambient": [], "water_creature": []
}
```

`features` **保持不变**（索引 4 = `minecraft:end_spike`，索引 10 = `minecraft:end_platform`），这样中央岛黑曜石柱、末影水晶与 `(100,49,0)` 到访平台都会按原版生成。

## 4. 茉地维度常量 `worldgen/MoliDimension.java`

```java
public final class MoliDimension {
    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("yuzusoft", "moli"));
    /** 到达平台中心（与原版末地一致）。 */
    public static final BlockPos ARRIVAL_POS = new BlockPos(100, 49, 0);
    /** 中央岛 BOSS 生成点。 */
    public static final Vec3 BOSS_SPAWN = new Vec3(0.5, 70.0, 0.5);
    private MoliDimension() {}
}
```

## 5. 传送门

### 5.1 `block/custom/MoliPortalBlock.java`

```java
public class MoliPortalBlock extends EndPortalBlock {
    public MoliPortalBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        boolean fromMoli = level.dimension().equals(MoliDimension.LEVEL);
        ResourceKey<Level> key = fromMoli ? Level.OVERWORLD : MoliDimension.LEVEL;
        ServerLevel dest = level.getServer().getLevel(key);
        if (dest == null) return null;
        if (fromMoli) {
            if (entity instanceof ServerPlayer sp) {
                return sp.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
            }
            Vec3 v = entity.adjustSpawnLocation(dest, dest.getSharedSpawnPos()).getBottomCenter();
            return new DimensionTransition(dest, v, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(),
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }
        Vec3 v = ServerLevel.END_SPAWN_POINT.getBottomCenter();
        EndPlatformFeature.createEndPlatform(dest, BlockPos.containing(v).below(), true);
        if (entity instanceof ServerPlayer) v = v.subtract(0, 1, 0);
        buildReturnPortal(dest);            // 建 3×3 竖墙返回门（见 5.3）
        return new DimensionTransition(dest, v, entity.getDeltaMovement(), Direction.WEST.toYRot(),
                entity.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }
}
```

同时覆写 `codec()` 返回 `simpleCodec(MoliPortalBlock::new)`，避免继承到 `EndPortalBlock.CODEC` 导致方块序列化类型错位。

### 5.2 注册（`block/ModBlocks.java`）

```java
public static final DeferredBlock<MoliPortalBlock> MOLI_PORTAL = BLOCKS.register("moli_portal",
        () -> new MoliPortalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL)));
```

在既有 `addValidBlocks(BlockEntityTypeAddBlocksEvent)` 中追加：

```java
event.modify(BlockEntityType.END_PORTAL, MOLI_PORTAL.get());
```

否则 `TheEndPortalBlockEntity.validateBlockState` 会抛 “Invalid block entity minecraft:end_portal”。

### 5.3 到达侧返回门

`MoliPortalBlock.buildReturnPortal(ServerLevel dest)`：把 `(102, 50..52, -1..1)` 共 9 格设为 `ModBlocks.MOLI_PORTAL.get().defaultBlockState()`（仅替换空气/可替换方块）。玩家到达 `(100.5, 49/50, 0.5)`，脸朝西（-X），身后 +X 即返回门。

## 6. 12 头颅激活与左键敲眼

### 6.1 `worldgen/MoliSavedData.java`

全局存档（存于主世界 `server.overworld().getDataStorage()`，名 `yuzusoft_moli`）：

```java
public class MoliSavedData extends SavedData {
    public static final String NAME = "yuzusoft_moli";
    private final Set<BlockPos> frameHeads = new HashSet<>();
    private boolean bossSpawned;

    public static MoliSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(MoliSavedData::new, MoliSavedData::load), NAME);
    }
    public static MoliSavedData load(CompoundTag tag, HolderLookup.Provider registries) { /* NbtUtils.readBlockPos 列表 */ }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) { /* NbtUtils.writeBlockPos 列表 + bossSpawned */ }
    // frameHeads：add/remove/contains；bossSpawned：get/set + setDirty
}
```

### 6.2 `event/MoliPortalEvents.java`（游戏总线，`@EventBusSubscriber(modid = MODID)`）

**右键放头** — `UseItemOnBlockEvent`，只处理 `UsePhase.ITEM_BEFORE_BLOCK`：

1. 手持物品 == `ModItems.headItem(MobSkullType.HITACHI_MAKO)`，目标方块 == `Blocks.END_PORTAL_FRAME`，且 `HAS_EYE == false`，且该坐标不在 `frameHeads` 中。
2. 双端 `cancelWithResult(ItemInteractionResult.SUCCESS)`（阻止 `BlockItem#useOn` 把头颅方块放到别处、阻止挖掘）。
3. 服务端：`level.setBlock(pos, state.setValue(HAS_EYE, true), 3)`；`frameHeads.add(pos)`；`setDirty()`；`level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, ...)`；非创造模式 `stack.shrink(1)`；调用 `tryActivate(level, pos)`。

**左键敲眼/敲头** — `PlayerInteractEvent.LeftClickBlock`：

1. 手持物品为茉子头，目标方块为 `END_PORTAL_FRAME` 且 `HAS_EYE == true`。
2. **双端** `event.setCanceled(true)`（阻止挖掘，含创造模式）。
3. 服务端：
   - 若 `pos` 在 `frameHeads` → 移除记录 + `HAS_EYE=false` + 掉落 `hitachi_mako_head` + `removeActivePortal(level, pos)`（见 6.3）。
   - 否则 → `HAS_EYE=false` + 掉落 `Items.ENDER_EYE`（即“打下末影之眼，恢复正常末地传送门”）。

**首次进入刷 BOSS** — `PlayerTickEvent.Post`（见第 8 节）。

### 6.3 环校验与激活

`tryActivate(ServerLevel level, BlockPos clicked)`：

- 对候选原点 `ox, oz ∈ [-4, 0]`：`x0 = clicked.x + ox`、`z0 = clicked.z + oz`（Y 取 `clicked.y`）。
- 环位置 = `(x0+1..x0+3, z0)` ∪ `(x0+1..x0+3, z0+4)` ∪ `(x0, z0+1..z0+3)` ∪ `(x0+4, z0+1..z0+3)`（共 12 个，5×5 去 4 角）。
- 12 个位置必须同时满足：是 `END_PORTAL_FRAME`、`HAS_EYE == true`、且在 `frameHeads` 中。
- 命中后把内部 3×3（`x0+1..x0+3, z0+1..z0+3`）的**空气**替换为 `yuzusoft:moli_portal`。
- `removeActivePortal(level, pos)`：用同一套候选扫描找到包含该 pos 的环，把内部 3×3 中的 `yuzusoft:moli_portal` 设为空气；找不到环时直接扫描 pos 周围 3×3 中的 moli_portal 并清除。

## 7. BOSS 茉影龙

### 7.1 注册（`entity/ModEntities.java`）

```java
public static final DeferredHolder<EntityType<?>, EntityType<MoliShadowDragon>> MOLI_SHADOW_DRAGON =
        ENTITY_TYPES.register("moli_shadow_dragon",
                () -> EntityType.Builder.<MoliShadowDragon>of(MoliShadowDragon::new, MobCategory.MONSTER)
                        .fireImmune()
                        .sized(16.0F, 8.0F)
                        .clientTrackingRange(10)
                        .build("moli_shadow_dragon"));
```

`event/EntityAttributeHandler#onAttributeCreation` 追加：

```java
event.put(ModEntities.MOLI_SHADOW_DRAGON.get(), EnderDragon.createAttributes().build());
```

### 7.2 `entity/custom/MoliShadowDragon.java`（`extends EnderDragon`）

| 成员 | 行为 |
| --- | --- |
| 构造 | `super(type, level)`（父类内部仍用 `EntityType.ENDER_DRAGON`，故必须 override `getType()`） |
| `getType()` | 返回 `ModEntities.MOLI_SHADOW_DRAGON.get()` |
| `bossEvent` | `new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10)`，`setDarkenScreen(true)` |
| `aiStep()` | `super.aiStep()`；服务端更新血条与附近玩家；执行苦无射击逻辑（见下） |
| `startSeenByPlayer/stopSeenByPlayer` | 若可用则直接增删玩家；否则在 `aiStep` 中按 100 格距离增删 |
| `getAmbientSound()` | `ModSounds.SHADOW_ASSASSIN_AMBIENT.get()` |
| `getHurtSound(DamageSource)` | `ModSounds.SHADOW_ASSASSIN_HURT.get()` |
| `getDeathSound()` | `ModSounds.SHADOW_ASSASSIN_DEATH.get()` |
| `dropCustomDeathLoot(DamageSource, int, boolean)` | `super` 后若 `level.getGameRules().getBoolean(RULE_DOMOBLOOT)` → `spawnAtLocation(new ItemStack(Blocks.DRAGON_EGG))` |
| `remove(RemovalReason)` | `bossEvent.removeAllPlayers()` 后 `super.remove` |

**苦无射击**：

```java
EnderDragonPhase<?> phase = getPhaseManager().getCurrentPhase().getPhase();
boolean flaming = phase == EnderDragonPhase.SITTING_FLAMING;
if (flaming) {
    if (!firing) { firing = true; kunaiTicks = 0; kunaiRemaining = 20; }   // 进入该阶段时开始
    if (kunaiTicks <= 0 && kunaiRemaining > 0) {
        fireKunai(); kunaiRemaining--; kunaiTicks = 8;                      // 0.4s = 8 tick
    }
    if (kunaiTicks > 0) kunaiTicks--;
} else { firing = false; kunaiRemaining = 0; }
```

`fireKunai()`：从 `this.head` 位置向最近玩家（`level().getNearestPlayer(this, 64.0)`，可为 null 时改用 `level().players()` 最近者）发射：

```java
ShadowDartEntity dart = new ShadowDartEntity(level(), this);
dart.setPos(from.x, from.y, from.z);
dart.shoot(to.x - from.x, to.y - from.y, to.z - from.z, 2.0F, 1.0F);
level().addFreshEntity(dart);
playSound(ModSounds.SHADOW_DART_THROW.get(), 2.0F, 1.0F);
```

### 7.3 龙息替换 `mixin/DragonSittingFlamingPhaseMixin.java`

```java
@Mixin(DragonSittingFlamingPhase.class)
public class DragonSittingFlamingPhaseMixin {
    @Redirect(method = "doServerTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean yuzusoft$noBreathOnMoliDragon(Level level, Entity entity) {
        if (this.dragon instanceof MoliShadowDragon) return false;
        return level.addFreshEntity(entity);
    }

    @Inject(method = "doClientTick", at = @At("HEAD"), cancellable = true)
    private void yuzusoft$noBreathParticles(CallbackInfo ci) {
        if (this.dragon instanceof MoliShadowDragon) ci.cancel();
    }
}
```

`yuzusoft.mixins.json` 的 `mixins` 数组追加 `"DragonSittingFlamingPhaseMixin"`。

### 7.4 战斗事件 `event/MoliBossEvents.java`（游戏总线）

- `LivingIncomingDamageEvent`：`event.getSource().getEntity() instanceof MoliShadowDragon` 且目标仍是存活的 `LivingEntity` → `addEffect(new MobEffectInstance(ModEffects.EFFECT_0721.get(), 200, 1))`（Ⅱ 级）。
- `LivingExperienceDropEvent`：`event.getEntity() instanceof MoliShadowDragon` → `event.setDroppedExperience(event.getOriginalExperience() * 2)`。

### 7.5 首次生成 `MoliBossEvents#onPlayerTick(PlayerTickEvent.Post)`

```java
if (!(event.getEntity() instanceof ServerPlayer sp)) return;
ServerLevel level = sp.serverLevel();
if (!level.dimension().equals(MoliDimension.LEVEL)) return;
MoliSavedData data = MoliSavedData.get(sp.server);
if (data.isBossSpawned()) return;
double radius = 128.0;
List<MoliShadowDragon> existing = level.getEntitiesOfClass(MoliShadowDragon.class,
        new AABB(sp.blockPosition()).inflate(radius * 2));
if (!existing.isEmpty()) { data.setBossSpawned(true); return; }
data.setBossSpawned(true);
MoliShadowDragon dragon = ModEntities.MOLI_SHADOW_DRAGON.get().create(level);
dragon.moveTo(MoliDimension.BOSS_SPAWN.x, MoliDimension.BOSS_SPAWN.y, MoliDimension.BOSS_SPAWN.z, 0.0F, 0.0F);
level.addFreshEntity(dragon);
```

### 7.6 渲染

- `entity/client/MoliShadowDragonRenderer.java`：`extends EntityRenderer<MoliShadowDragon>`，模型复用 `EnderDragonRenderer.DragonModel`（`bakeLayer(EnderDragonRenderer.MODEL_LOCATION)`；若该常量不可见则在 `RegisterLayerDefinitions` 注册自有 `yuzusoft:moli_shadow_dragon#main`）。`render` / `renderRays` / `renderCrystalBeams` 逐行移植原版 `EnderDragonRenderer`（仅把泛型换成 `MoliShadowDragon`），`getTextureLocation` 返回 `yuzusoft:textures/entity/moli_shadow_dragon.png`。
- 在 `entity/client/ModClientEvents#registerRenderers` 中追加：
  `event.registerEntityRenderer(ModEntities.MOLI_SHADOW_DRAGON.get(), MoliShadowDragonRenderer::new);`

## 8. 其它接线

| 文件 | 改动 |
| --- | --- |
| `entity/ModEntities.java` | 追加 `MOLI_SHADOW_DRAGON` |
| `event/EntityAttributeHandler.java` | 追加属性注册 |
| `block/ModBlocks.java` | 追加 `MOLI_PORTAL`；`addValidBlocks` 追加 END_PORTAL |
| `entity/client/ModClientEvents.java` | 追加渲染器注册 |
| `worldgen/ModSpawnPlacements.java` | 茉子生成规则：维度为 `yuzusoft:moli` 时跳过 `canSeeSky`（该维度 `has_skylight=false`，否则永远刷不出茉子） |
| `mixin/DragonSittingFlamingPhaseMixin.java` + `yuzusoft.mixins.json` | 龙息替换 |
| `lang/zh_cn.json` / `lang/en_us.json` | `entity.yuzusoft.moli_shadow_dragon`（茉影龙 / Moli Shadow Dragon）、`block.yuzusoft.moli_portal`（茉地传送门 / Moli Portal） |

## 9. 资源

`assets/yuzusoft/textures/entity/moli_shadow_dragon.png`：

1. 从 `client-extra` jar 提取 `assets/minecraft/textures/entity/enderdragon/dragon.png`。
2. 用 PowerShell `System.Drawing` 把 `assets/yuzusoft/textures/block/hitachi_mako_head_front.png`（16×16）贴到目标图 `(128, 46)` 处 16×16 区域。
3. 输出到上述路径。

## 10. 验收标准

1. 用 12 个茉子头右键放满头框 → 内部 3×3 变成 `yuzusoft:moli_portal`，跳入后到达茉地 `(100,49,0)` 平台，身后 `(102,50..52,-1..1)` 有返回门。
2. 从茉地返回主世界正常；把任一头敲掉后传送门方块消失、框恢复空。
3. 框上原版末影之眼：手持茉子头左键 → 眼睛被敲落成掉落物，框变空（创造模式也不会挖掉框）。
4. 茉地地形：石砖地面/岛屿、10 根黑曜石柱 + 末影水晶、中央岛 + 外岛；茉子与茉优会自然生成。
5. 首次进入茉地自动出现茉影龙（紫色 BOSS 条）；重复进入不重复生成。
6. 茉影龙：头顶正面显示茉子头；进入俯冲吐息阶段时**没有**龙息云/粒子，改为 20 发苦无（约 0.4s 一发）；被其撞击获得 `0721 II`；死亡掉落龙蛋且经验为原版 2 倍；音效为茉子。
7. `./gradlew compileJava` 通过。

## 11. 验证步骤（需用户确认后执行）

> 依 AGENTS.md，运行 Gradle 属高风险操作，须先获得用户确认。

1. `./gradlew compileJava` → 修正编译错误（重点：`ServerBossEvent` 玩家集合 API、`EnderDragonRenderer.MODEL_LOCATION` 可见性、`SavedData` 泛型、Mixin `@Redirect` 描述符）。
2. `./gradlew build` → 产出 jar（用户确认后）。
3. 用户进游戏按第 10 节逐条验收。

## 12. 不在本次范围

- 不做茉地的独立生物群系变体（单一 `yuzusoft:moli` biome）。
- 不实现茉地版「末地城 / 末影龙战斗状态机（EndDragonFight）」。
- 不做自定义传送门框架方块（沿用原版 `END_PORTAL_FRAME`）。
- 不新增网络包、不新增 GUI、不做数据生成（资源文件手写）。
