# Spec：剪下融合生物头颅后客户端立即显示无头躯体

## 1. 问题与目标

**现象**：用原版剪刀剪下融合生物（HEAD 槽装着头颅方块物品）的头颅后，
服务端逻辑已把实体冻结为无头躯体（`DECAPITATED_BODY` 存在、HEAD 槽已清空、
掉落头颅），但玩家画面没有变化——仍然看到融合生物的头。

**目标**：剪头瞬间，所有追踪该实体的客户端都立刻表现为「无头躯体」：
不再绘制装入的头颅，也不显示躯体原模型的头部。

## 2. 根因（已核实，NeoForge 21.1.235 / MC 1.21.1 源码）

1. **无头标记本身同步正常，不是问题所在。**
   `AttachmentHolder#setData` 内部调用 `syncData(type)`；
   `Entity#syncData` 直接调用 `AttachmentSync.syncEntityUpdate(this, type)`
   （已从 `Entity.java` 补丁产物核实）。该调用是同步的，不依赖实体 tick，
   因此 `onEntityTick(EntityTickEvent.Pre)` 取消 tick **不会**阻断 `DECAPITATED_BODY` 下发。

2. **真正没同步的是 HEAD 槽的清空。**
   `DecapitationEvents#onShearsInteract` 在保存躯体 NBT 前执行
   `living.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY)`；
   但 1.21.1 的装备变更检测与发包发生在 `LivingEntity#tick()` 内部的
   `detectEquipmentUpdates()`（mojmap 行 2598–2607，`handleEquipmentChanges` 中
   `new ClientboundSetEquipmentPacket(id, list)` 后 `ServerChunkCache#broadcast`）。

3. `DecapitationEvents#onEntityTick` 对带 `DECAPITATED_BODY` 的实体直接
   `event.setCanceled(true)`，服务端不再进入 `LivingEntity#tick()`，
   于是 HEAD 清空永远检测不到、也发不出去。

4. 结果：
   - 客户端 `DECAPITATED_BODY = true` → `ModClientEvents` 隐藏模型原头部；
   - 客户端 HEAD 槽仍是旧头颅 → `CustomHeadLayer` 继续绘制装入的头颅；
   - 画面上就是「头还在」，与剪头前一致。

5. **为什么放置的躯体正常**：`DecapitatedBodyItem` 生成的是**新实体**，
   其 NBT 里的 HEAD 早已为空，且 `ServerEntity#sendPairingData` 在实体配对时
   走 `AttachmentSync.syncInitialEntityAttachments`，所以初始状态就正确。

## 3. 决策（需用户批准）

| 项 | 决策 |
| --- | --- |
| 修复方式 | 在冻结处显式补发一次 `ClientboundSetEquipmentPacket`（仅 HEAD 槽） |
| 发包范围 | `ServerLevel#getChunkSource().broadcast(entity, packet)`，即所有追踪该实体的玩家 |
| 为什么不用「延迟一 tick 再取消」 | 会改变冻结语义（多跑一 tick 的 AI/物理），且依赖时序 |
| 为什么不改 `onEntityTick` 放行装备检测 | `LivingEntity#tick()` 是整体方法，无法只放行装备检测 |
| 兼容性 | 普通生物剪头时 HEAD 本就为空，补发空槽无副作用 |

已核实 1.21.1 签名：
- `new ClientboundSetEquipmentPacket(int entityId, List<Pair<EquipmentSlot, ItemStack>>)`
  （`javap` 反查 client jar：`(ILjava/util/List<com.mojang.datafixers.util.Pair<bsy, cuq>>;)V`，
  `bsy = EquipmentSlot`，`cuq = ItemStack`）
- `ServerChunkCache#broadcast(Entity, Packet)`（mojmap 475–476 行）

## 4. 代码改动清单（精确到文件与成员）

### 4.1 `src/main/java/cn/autoforged/yuzusoft/event/DecapitationEvents.java`

新增 import：

```java
import com.mojang.datafixers.util.Pair;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import java.util.List;
```

在 `freezeAsHeadlessBody(LivingEntity living, CompoundTag bodyTag)` 内、
`living.setData(...)` 之后补发 HEAD 槽：

```java
if (living.level() instanceof ServerLevel serverLevel) {
    serverLevel.getChunkSource().broadcast(living,
            new ClientboundSetEquipmentPacket(living.getId(),
                    List.of(Pair.of(EquipmentSlot.HEAD, living.getItemBySlot(EquipmentSlot.HEAD)))));
}
```

说明：
- 该方法只在 `onShearsInteract` 调用，HEAD 清空已在其之前完成，
  因此这里读到的就是最终的 HEAD 槽值（融合体为 `ItemStack.EMPTY`）；
- 不做全槽位广播，只发 HEAD，避免多余流量；
- 不改动 `onEntityTick` 的 tick 取消逻辑，冻结语义保持不变。

### 4.2 不改的文件

- `component/ModAttachments.java`：`DECAPITATED_BODY` 的 `.sync(...)` 已正确，无需改。
- `event/ModClientEvents.java`：渲染判定逻辑正确，无需改。
- `item/custom/DecapitatedBodyItem.java`：放置路径本来就正确，无需改。
- `head/FusionAssembler.java`：融合路径正常，无需改。

## 5. 不做的事

- 不重写/新增任何渲染层或模型。
- 不改动融合、掉落、拾取、复活逻辑。
- 不新增附件、不新增网络包。
- 不运行 Gradle（用户自行编译）。

## 6. 验证步骤（用户执行）

1. 编译（IDE Build Project 或 `gradlew build`），确认导入与泛型无误。
2. 融合体取头：对血量 ≤ 20% 的融合生物（如「天音躯体 + 宁宁头」）右键剪刀：
   - 画面**立刻**变成无头躯体（既无宁宁头骷髅，也无天音原头部）；
   - 头颅物品正常掉落；躯体仍可空手挖起。
3. 普通生物取头：任意血量 ≤ 20% 的普通生物剪头后仍为无头躯体，无回归。
4. 放置：拾起躯体物品再放下，仍是无头；重新安放头颅后恢复为融合体并显示头颅。
5. 多人验证：第二名玩家在旁观察，剪头瞬间也应同步看到头消失。
6. 重载：退出重进/区块重载后躯体仍保持无头。

## 7. 风险与边界

- `ClientboundSetEquipmentPacket` 是原版协议包，直接构造属于常规做法；
  若未来版本包结构变化，编译期即可发现。
- 广播对象来自 `ServerChunkCache#broadcast`，与该实体追踪列表一致，
  不会漏发给旁观者，也不会发给未加载区块的玩家。
- 本修复只解决「剪头瞬间」的显示；`DECAPITATED_BODY` 的持久化与初始同步路径不变。
