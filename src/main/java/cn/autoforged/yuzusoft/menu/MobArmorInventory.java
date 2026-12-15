package cn.autoforged.yuzusoft.menu;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * 绑定生物实际装备栏的 6 格容器。
 * 索引 0–5 依次对应主手 / 副手 / 头盔 / 胸甲 / 护腿 / 靴子。
 */
public class MobArmorInventory extends SimpleContainer {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private final Mob mob;

    public MobArmorInventory(Mob mob) {
        super(SLOTS.length);
        this.mob = mob;
        for (int i = 0; i < SLOTS.length; i++) {
            super.setItem(i, mob.getItemBySlot(SLOTS[i]));
        }
    }

    public Mob mob() {
        return mob;
    }

    @Nullable
    public static EquipmentSlot slotType(int index) {
        return index >= 0 && index < SLOTS.length ? SLOTS[index] : null;
    }

    /** 始终读取实体当前实际装备，避免与外部换装脱节。 */
    @Override
    public ItemStack getItem(int index) {
        EquipmentSlot slot = slotType(index);
        return slot != null ? mob.getItemBySlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        EquipmentSlot slot = slotType(index);
        if (slot == null) {
            return;
        }
        if (!mob.level().isClientSide) {
            mob.setItemSlot(slot, stack);
            // 掉率 > 1.0 才会"无条件必掉"：原版 dropCustomDeathLoot 里只有 chance > 1.0 时
            // 才忽略 lastHurtByPlayerTime（1.0 仅在被玩家击杀时掉落，/kill、摔死、被其他生物打死都会丢失）。
            mob.setDropChance(slot, 2.0F);
        }
        super.setItem(index, stack);
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        EquipmentSlot slot = slotType(index);
        if (slot == null) {
            return false;
        }
        if (slot.getType() == EquipmentSlot.Type.HAND) {
            return true;
        }
        return stack.canEquip(slot, mob);
    }
}
