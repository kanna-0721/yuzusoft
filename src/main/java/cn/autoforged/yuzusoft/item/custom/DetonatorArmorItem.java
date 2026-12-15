package cn.autoforged.yuzusoft.item.custom;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * 起爆器护甲：附魔行为与下界合金一致，但永远不能接受「爆炸保护」。
 * <p>
 * 覆写 {@link #supportsEnchantment} 同时覆盖附魔台（内部走 isPrimaryItemFor）
 * 与生存模式铁砧的支持性检查；创造模式铁砧的绕过由事件层兜底。
 */
public class DetonatorArmorItem extends ArmorItem {

    public DetonatorArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.BLAST_PROTECTION)
                && super.supportsEnchantment(stack, enchantment);
    }
}
