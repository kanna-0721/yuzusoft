package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.event.KuramaAttackBonus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 仙贝：8 饱食度 + 12 饱和度，饱食度满时也能吃。
 * 食用后自身近战攻击力永久 +0.1，累计最多 +9.0，到上限后再吃不再增加。
 */
public class SenbeiItem extends Item {

    public SenbeiItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        ItemStack result = super.finishUsingItem(stack, level, livingEntity);
        if (!level.isClientSide && livingEntity instanceof Player player) {
            int tenths = player.getData(ModAttachments.SENBEI_ATTACK_TENTHS);
            if (tenths >= KuramaAttackBonus.MAX_TENTHS) {
                player.displayClientMessage(Component.translatable(
                        "message.yuzusoft.kurama.attack_bonus_max",
                        String.format("%.1f", KuramaAttackBonus.MAX_TENTHS * 0.1D)), true);
                return result;
            }
            tenths++;
            player.setData(ModAttachments.SENBEI_ATTACK_TENTHS, tenths);
            KuramaAttackBonus.apply(player);
            player.displayClientMessage(Component.translatable(
                    "message.yuzusoft.kurama.attack_bonus", String.format("%.1f", tenths * 0.1D)), true);
        }
        return result;
    }
}
