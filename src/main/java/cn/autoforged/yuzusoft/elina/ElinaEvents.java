package cn.autoforged.yuzusoft.elina;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 艾莉娜（并入自 Elina 工程）：游戏总线上拦截聊天（猜数字 / 21 点输入）与玩家退出清理。
 * 原 Elina 的 GeneratedMod 用 addListener 手动挂这两处，迁入后改用 @EventBusSubscriber(GAME) 自动注册。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ElinaEvents {
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (ElinaGameplay.isGameActive(event.getPlayer().getUUID())) {
            event.setCanceled(true);
            ElinaGameplay.handleChat(event.getPlayer(), event.getRawText());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ElinaGameplay.clearForPlayer(event.getEntity().getUUID());
    }

    private ElinaEvents() {}
}
