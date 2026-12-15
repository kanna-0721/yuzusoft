package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.item.custom.DetonatorArmorItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 起爆器护甲的被动效果与附魔限制：
 * <ul>
 *   <li>每穿 1 件，受到的爆炸伤害 -25%；穿满 4 件免疫爆炸伤害。</li>
 *   <li>铁砧不能给起爆器护甲打上爆炸保护（创造模式绕过支持性检查时兜底）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class DetonatorArmorEvents {
    /** 每件护甲提供的爆炸伤害减免比例。 */
    private static final float REDUCTION_PER_PIECE = 0.25F;

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }
        if (!event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            return;
        }

        int pieces = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DETONATOR_HELMET.get())) {
            pieces++;
        }
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DETONATOR_CHESTPLATE.get())) {
            pieces++;
        }
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.DETONATOR_LEGGINGS.get())) {
            pieces++;
        }
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.DETONATOR_BOOTS.get())) {
            pieces++;
        }
        if (pieces <= 0) {
            return;
        }

        if (pieces >= 4) {
            event.setCanceled(true);
        } else {
            event.setAmount(event.getAmount() * (1.0F - REDUCTION_PER_PIECE * pieces));
        }
    }

    /** 创造模式铁砧会绕过 supportsEnchantment 支持性检查，这里兜底拦截爆炸保护。 */
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        if (!(event.getLeft().getItem() instanceof DetonatorArmorItem)) {
            return;
        }
        if (hasBlastProtection(event.getRight())) {
            event.setCanceled(true);
        }
    }

    private static boolean hasBlastProtection(ItemStack stack) {
        return hasBlastProtection(stack.get(DataComponents.STORED_ENCHANTMENTS))
                || hasBlastProtection(stack.get(DataComponents.ENCHANTMENTS));
    }

    private static boolean hasBlastProtection(ItemEnchantments enchantments) {
        if (enchantments == null || enchantments.isEmpty()) {
            return false;
        }
        return enchantments.keySet().stream()
                .anyMatch(holder -> holder.is(Enchantments.BLAST_PROTECTION));
    }
}
