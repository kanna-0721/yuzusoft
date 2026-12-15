package cn.autoforged.yuzusoft.natsume;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;

/**
 * 咖啡厅员工交易菜单。服务端 {@link MerchantMenu#stillValid} 恒为 true，
 * 避免玩家物种 / 交易玩家在后续 tick 被清空时，服务端把刚打开的界面立刻判定失效并关闭（闪现）。
 * {@code getType()} 仍继承自 MerchantMenu（MenuType.MERCHANT），因此客户端沿用原生村民交易界面，无需额外注册 screen。
 *
 * 槽位约定（与原版 MerchantMenu 一致）：0 / 1 = 交易输入槽，2 = 交易结果槽。
 * 这里覆写 {@link #slotsChanged(Container)} 用于播发「放在交易槽的物品没有可匹配交易」时的失败音。
 */
public class NatsumeMerchantMenu extends MerchantMenu {
    /** 防止同一次放入被连续多次触发失败音 */
    private boolean failSoundArmed = true;
    /** 关联的员工实体（用于获取交易玩家 / 播放失败音） */
    private final NatsumeEntity entity;

    public NatsumeMerchantMenu(int id, Inventory inventory, Merchant merchant) {
        super(id, inventory, merchant);
        this.entity = merchant instanceof NatsumeEntity ne ? ne : null;
    }

    @Override
    public boolean stillValid(Player player) {
        // 服务端永不因 this 失效自动关闭；由玩家主动关闭 / 实体移除触发关闭。
        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container); // 原版逻辑会按输入槽内容刷新结果槽
        // 输入槽有物品，但结果槽为空 => 该物品没有可匹配的上架交易 => 播放失败音（仅服务端、发给交易玩家）
        boolean hasInput = !getSlot(0).getItem().isEmpty() || !getSlot(1).getItem().isEmpty();
        boolean resultEmpty = getSlot(2).getItem().isEmpty();
        if (hasInput && resultEmpty) {
            if (failSoundArmed) {
                failSoundArmed = false;
                Player tp = entity != null ? entity.getTradingPlayer() : null;
                if (tp instanceof ServerPlayer sp) {
                    sp.playNotifySound(CoffeeSounds.NATSUME_TRADE_FAIL.get(),
                            SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
            }
        } else {
            failSoundArmed = true;
        }
    }
}
