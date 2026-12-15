package cn.autoforged.yuzusoft.perfume;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 香水瓶（并入自 kiss 工程）：无序合成获得，耐久 20；
 * 手持右键任意生物即可亲吻，目标获得魅惑状态（逻辑见 {@link PerfumeKissEvents}）。
 */
public class PerfumeItem extends Item {
    public PerfumeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.yuzusoft.perfume").withStyle(ChatFormatting.GRAY));
        int left = Math.max(stack.getMaxDamage() - stack.getDamageValue(), 0);
        tooltip.add(Component.translatable("tooltip.yuzusoft.perfume.uses", left).withStyle(ChatFormatting.DARK_AQUA));
    }
}
