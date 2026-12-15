# Tasks：剪下融合生物头颅后客户端立即显示无头躯体

## 实现

- [x] `DecapitationEvents.java` 新增导入：
      `com.mojang.datafixers.util.Pair`、
      `net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket`、
      `java.util.List`
- [x] `DecapitationEvents#freezeAsHeadlessBody` 在 `setData(DECAPITATED_BODY, ...)`
      之后补发 HEAD 槽装备包：
      `ServerLevel#getChunkSource().broadcast(living, new ClientboundSetEquipmentPacket(
      living.getId(), List.of(Pair.of(EquipmentSlot.HEAD, living.getItemBySlot(EquipmentSlot.HEAD)))));`
- [x] 确认 `onShearsInteract` 中「清空 HEAD → save → freeze」顺序保持不变
- [x] 不改 `onEntityTick` 的 tick 取消逻辑

## 验证（用户执行）

- [ ] 编译通过（无导入/泛型错误）
- [ ] 融合体剪头：画面立即变为无头躯体，头颅正常掉落
- [ ] 普通生物剪头：无回归
- [ ] 躯体物品放置后仍无头；重新安头可恢复融合
- [ ] 旁观玩家同步看到头消失
- [ ] 区块重载后仍保持无头
