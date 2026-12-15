# Spec：融合体显示装入的头颅，而不是躯体原头部

## 1. 问题与目标

**现象**：把 A 生物的头颅安放到 B 生物的躯体上后，逻辑上生成的是「A 头 + B 身」的融合体，但玩家看到的仍是 B 的原本头部。典型如「宁宁的头 + 天音的躯体」。

**根因（已核实）**：

1. `cn.autoforged.yuzusoft.head.FusionAssembler#assemble` 只执行
   `body.setItemSlot(EquipmentSlot.HEAD, headStack)`，显示完全依赖原版
   `net.minecraft.client.renderer.entity.layers.CustomHeadLayer`。
2. `CustomHeadLayer` 只在 `HumanoidMobRenderer` 构造器里自动添加（NeoForge 1.21.1 源码已核实）。
   下列躯体渲染器直接继承 `MobRenderer`/`LivingEntityRenderer`，**没有该 layer**，
   因此 HEAD 槽里的头颅物品完全不渲染：
   - `FrostGuardianRenderer`（巡 / `inaba_meguru`）
   - `HumanoidCreatureRenderer`（天音、维滋 / `tanikaze_amane`）
   - `VillageGuardianRenderer`、`EvilNanamiRenderer`（七海 / `arihara_nanami`）
   - `SuzuneRenderer`、`XiaoxiRenderer`、`WaterSpiritRenderer`
   - `FrostGuardianV2Renderer`、`Cat0721Renderer`、`SleepySpiritRenderer`
3. 融合体也没有像 `DECAPITATED_BODY` 那样隐藏躯体原头部，
   所以玩家看到的就是躯体原生物的头。

**目标**：所有可被剪头/可作躯体的生物，在 HEAD 槽放入头颅物品后，
渲染结果应是「该头颅替换原头部」，而不是原头部。

## 2. 决策（已定，需用户批准）

| 项 | 决策 |
| --- | --- |
| 渲染方式 | 复用原版 `CustomHeadLayer`，不自己重写骷髅绘制 |
| 覆盖范围 | 所有「有头颅绑定、可作躯体」的渲染器，一次补齐，避免只修巡/天音/七海 |
| 原头部处理 | 渲染前隐藏模型头部部件，渲染后恢复（与无头躯体同一套逻辑） |
| 隐藏判定 | 实体是 `Mob` 且 HEAD 槽物品为「方块物品 + `AbstractSkullBlock`」；`CustomHeadLayer` 正是只在这种条件下绘制，判定与绘制严格一致 |
| 玩家/盔甲架 | 不处理（`entity instanceof Mob` 已排除） |
| 兼容性 | 已有 `HumanoidMobRenderer` 系自带 `CustomHeadLayer`，不重复添加 |

## 3. 代码改动清单（精确到文件与成员）

### 3.1 让自定义模型可被 `CustomHeadLayer` 使用

`CustomHeadLayer<T, M extends EntityModel<T> & HeadedModel>` 要求模型实现
`HeadedModel#getHead()`。以下 5 个模型补上：

1. `src/main/java/cn/autoforged/yuzusoft/entity/client/HumanoidCreatureModel.java`
   - 声明改为 `extends HierarchicalModel<T> implements ArmedModel, HeadedModel`
   - 新增：`@Override public ModelPart getHead() { return this.head; }`
2. `src/main/java/cn/autoforged/yuzusoft/entity/client/FrostGuardianModel.java`
   - `implements HeadedModel`，`getHead()` 返回 `this.head`
3. `src/main/java/cn/autoforged/yuzusoft/entity/client/VillageGuardianModel.java`
   - `implements HeadedModel`，`getHead()` 返回 `this.head`
4. `src/main/java/cn/autoforged/yuzusoft/entity/client/SleepySpiritModel.java`
   - `implements HeadedModel`，`getHead()` 返回 `this.head`
5. `src/main/java/cn/autoforged/yuzusoft/entity/client/Cat0721Model.java`
   - `implements HeadedModel`，`getHead()` 返回 `OcelotModel` 的 `protected final ModelPart head`

### 3.2 给缺失的渲染器添加 `CustomHeadLayer`

统一写法（构造器内，`super(...)` 之后）：

```java
this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
```

目标文件：

1. `entity/client/FrostGuardianRenderer.java`（巡）
2. `entity/client/HumanoidCreatureRenderer.java`（天音 / 维滋）
3. `entity/client/VillageGuardianRenderer.java`（七海）
4. `entity/client/EvilNanamiRenderer.java`（邪恶七海，复用 VillageGuardianModel）
5. `entity/client/SuzuneRenderer.java`
6. `entity/client/XiaoxiRenderer.java`
7. `entity/client/WaterSpiritRenderer.java`
8. `entity/client/FrostGuardianV2Renderer.java`
9. `entity/client/Cat0721Renderer.java`
10. `entity/client/SleepySpiritRenderer.java`

**不新增 layer**：所有 `HumanoidMobRenderer` 子类（夏目、鼓手、艾莉娜、栞、锤手、
吉他怪、丛雨、芳乃、七海守卫、幽灵丛雨、漂浮哨兵、闪光怪、吸血鬼、0721 双形态等）。

### 3.3 修正头部部件收集（补 hat 覆盖层）

`src/main/java/cn/autoforged/yuzusoft/block/client/DecapitatedBodyRenderHelper.java`

问题：`HumanoidCreatureModel` 等模型补上 `HeadedModel` 后会先命中 `HeadedModel` 分支，
只返回 `head`，而它们的 `hat` 是 root 的兄弟部件，会留下漂浮的头发/帽子层。

改动 `headParts(EntityModel<?>)` 判定顺序：

1. `HumanoidModel` → `head` + `hat`（保持现状）
2. `HierarchicalModel` → `root` 的 `head`（无则 `getAnyDescendantWithName("head")`）
   **加上** `root.hasChild("hat") ? root.getChild("hat") : 无`
3. `HeadedModel` → `getHead()`（覆盖猫等非 hierarchical 模型）
4. `CreeperModel` → `root().getChild("head")`（保持现状）

同时保留 `headParts(EntityRenderer<?>)` 重载不变。

### 3.4 融合体渲染前隐藏原头部

`src/main/java/cn/autoforged/yuzusoft/event/ModClientEvents.java`

将现有只判断 `DECAPITATED_BODY` 的 `onRenderLivingPre/Post` 扩展为：

```java
private static boolean shouldHideModelHead(LivingEntity entity) {
    if (entity.hasData(ModAttachments.DECAPITATED_BODY)) {
        return true;
    }
    if (!(entity instanceof Mob)) {
        return false; // 玩家 / 盔甲架不处理
    }
    ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
    return head.getItem() instanceof BlockItem blockItem
            && blockItem.getBlock() instanceof AbstractSkullBlock;
}
```

- `Pre`：`if (!shouldHideModelHead(event.getEntity())) return;` 后隐藏头部部件
- `Post`：同样判定后恢复可见

说明：`FUSION_BODY` 附件已同步，但这里用「HEAD 槽是头颅方块物品」判定，
与 `CustomHeadLayer` 的实际绘制条件完全一致，也不会误伤普通装备。

### 3.5 注释同步（仅注释，无逻辑）

- `head/FusionAssembler.java` 第 58、117 行注释：补充说明「需渲染器装有
  `CustomHeadLayer`，本工程已在缺失的渲染器补齐」。
- `entity/client/ModClientEvents.java` 的 `registerSkullModels` 注释保持不变。

## 4. 不做的事

- 不重写骷髅模型/贴图，不改 `MobSkullType`、`MobHeadRegistry`、掉落与融合逻辑。
- 不改变 `FusionAssembler` 的 HEAD 槽写入方式。
- 不删除/新增任何资源文件。
- 不运行 Gradle（用户自行编译）。

## 5. 验证步骤（用户执行）

1. 编译：`gradlew build`（或 IDE Build Project），确认无泛型/导入错误。
2. 取头：用原版剪刀对血量 ≤ 20% 的天音/巡/七海右键，得到头颅 + 无头躯体物品。
3. 融合：
   - 天音躯体 + 宁宁头 → 头顶显示宁宁头骨，**看不到**天音原头部；
   - 巡躯体 + 宁宁头 → 同上；
   - 七海躯体 + 任意其他角色头 → 同上。
4. 回归：
   - 无头躯体放置后仍完全不显示头部；
   - `HumanoidMobRenderer` 系躯体（夏目/鼓手/艾莉娜）融合后仍正常显示头颅；
   - 玩家自己戴头颅不受影响；
   - 0721 猫躯体 + 头颅、水灵躯体 + 头颅不崩溃且头颅可见。
5. 若头颅悬空/偏移：记录具体躯体与头颅组合，再按 `CustomHeadLayer` 的
   `scale(1.1875F, -1.1875F, -1.1875F)` + `translate(-0.5, 0, -0.5)` 调整模型头部枢轴，
   不在本次 Spec 内扩大改动。
