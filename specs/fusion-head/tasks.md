# Tasks：融合体显示装入的头颅

## 前置

- [x] 用户批准 `specs/fusion-head/spec.md`。

## 实现任务

1. **模型实现 HeadedModel**
   - [x] `entity/client/HumanoidCreatureModel.java`：`implements HeadedModel` + `getHead()`
   - [x] `entity/client/FrostGuardianModel.java`：同上
   - [x] `entity/client/VillageGuardianModel.java`：同上
   - [x] `entity/client/SleepySpiritModel.java`：同上
   - [x] `entity/client/Cat0721Model.java`：`implements HeadedModel`，`getHead()` 返回继承的 `head`

2. **补齐 CustomHeadLayer（10 个渲染器）**
   - [x] `FrostGuardianRenderer`（巡）
   - [x] `HumanoidCreatureRenderer`（天音 / 维滋）
   - [x] `VillageGuardianRenderer`（七海）
   - [x] `EvilNanamiRenderer`（邪恶七海）
   - [x] `SuzuneRenderer`
   - [x] `XiaoxiRenderer`
   - [x] `WaterSpiritRenderer`
   - [x] `FrostGuardianV2Renderer`
   - [x] `Cat0721Renderer`
   - [x] `SleepySpiritRenderer`

3. **头部部件收集支持 hat**
   - [x] `block/client/DecapitatedBodyRenderHelper.java`：
     调整 `headParts` 判定顺序；`HierarchicalModel` 额外加入 root 的 `hat`

4. **融合体隐藏原头部**
   - [x] `event/ModClientEvents.java`：
     新增 `shouldHideModelHead(LivingEntity)`；
     `onRenderLivingPre/Post` 改用该判定

5. **注释同步**
   - [x] `head/FusionAssembler.java` 第 58、117 行注释补充渲染器要求

## 验证任务（用户自行编译）

- [ ] `gradlew build` 通过
- [ ] 天音躯体 + 宁宁头：显示宁宁头，无天音原头部
- [ ] 巡躯体 + 宁宁头：同上
- [ ] 七海躯体 + 其他头：同上
- [ ] 无头躯体仍无头
- [ ] HumanoidMobRenderer 系融合体头颅正常
- [ ] 玩家戴头颅不受影响
