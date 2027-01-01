package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.SleepySpiritEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class SleepySpiritEvents {

    @SubscribeEvent
    public static void onPlayerWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.updateLevel()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        List<SleepySpiritEntity> spirits = level.getEntitiesOfClass(
                SleepySpiritEntity.class,
                player.getBoundingBox().inflate(16.0),
                SleepySpiritEntity::isSleeping);
        for (SleepySpiritEntity spirit : spirits) {
            spirit.wakeUpAndGift(player);
            // 与莉莉子一同睡醒时，3% 独立概率额外给一个茶园那优花刷怪蛋（不影响莉莉子本身掉落）
            if (player.getRandom().nextFloat() < 0.03F) {
                ItemStack egg = new ItemStack(ModItems.CHAZONO_NAYUKA_SPAWN_EGG.get());
                if (!player.getInventory().add(egg)) {
                    player.drop(egg, false);
                }
            }
        }
    }
}