package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 恐惧护符：放在背包里就会让小希的每一次攻击有概率吓退怪物。 */
public final class FearAmuletItem extends Item {
    public FearAmuletItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.yuzusoft.fear_amulet.tooltip"));
        tooltip.add(Component.translatable("item.yuzusoft.fear_amulet.chance",
                (int) Math.round(XiaoxiBalance.AMULET_CHANCE * 100.0D)));
    }
}
