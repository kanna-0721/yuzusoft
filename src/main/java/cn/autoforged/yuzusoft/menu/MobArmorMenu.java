package cn.autoforged.yuzusoft.menu;

import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * 生物装备栏菜单：主手 / 副手 / 头盔 / 胸甲 / 护腿 / 靴子 6 格 + 玩家背包。
 * 槽位布局与 MobBattle 的 ContainerArmor 保持一致。
 */
public class MobArmorMenu extends AbstractContainerMenu {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };
    private static final int ARMOR_SLOTS = SLOTS.length;
    /** 允许交互的最大距离平方（8 格）。 */
    private static final double MAX_DISTANCE_SQR = 64.0D * 64.0D;

    @Nullable
    private final Mob mob;
    /** 芳乃：主手 / 副手槽锁定（不可放入也不可取出），4 个盔甲槽仍可编辑。 */
    private final boolean lockHands;

    /** 服务端构造：绑定真实生物装备栏。 */
    public MobArmorMenu(int containerId, Inventory playerInventory, Mob mob) {
        this(containerId, playerInventory, mob, new MobArmorInventory(mob));
    }

    /**
     * 客户端构造：实体 id 由服务端额外数据写入。
     * 槽位内容由同步包填充，这里只需要占位容器。
     */
    public MobArmorMenu(int containerId, Inventory playerInventory, int entityId) {
        this(containerId, playerInventory,
                playerInventory.player.level().getEntity(entityId) instanceof Mob mob ? mob : null,
                new SimpleContainer(ARMOR_SLOTS));
    }

    private MobArmorMenu(int containerId, Inventory playerInventory, @Nullable Mob mob, Container armor) {
        super(ModMenus.MOB_ARMOR.get(), containerId);
        this.mob = mob;
        this.lockHands = mob != null && mob.getType() == ModEntities.GUARDIAN_TRADER.get();

        this.addSlot(new EquipSlot(armor, 0, 80, 17, false, null, lockHands));
        this.addSlot(new EquipSlot(armor, 1, 80, 35, false, null, lockHands));
        this.addSlot(new EquipSlot(armor, 2, 44, 17, true, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, false));
        this.addSlot(new EquipSlot(armor, 3, 44, 35, true, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, false));
        this.addSlot(new EquipSlot(armor, 4, 116, 17, true, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, false));
        this.addSlot(new EquipSlot(armor, 5, 116, 35, true, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS, false));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        8 + col * 18, 66 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 124));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return mob != null && mob.isAlive() && player.distanceToSqr(mob) <= MAX_DISTANCE_SQR;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return result;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        // 芳乃的手槽为只读：Shift 点击也不能移出。
        if (lockHands && (index == 0 || index == 1)) {
            return ItemStack.EMPTY;
        }

        if (index < ARMOR_SLOTS) {
            if (!this.moveItemStackTo(stack, ARMOR_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, ARMOR_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    /** 生物装备槽：护甲槽限制可装备物品，手槽允许任意物品；芳乃的手槽只读。 */
    private class EquipSlot extends Slot {
        private final boolean armor;
        private final boolean locked;

        EquipSlot(Container container, int index, int x, int y,
                  boolean armor, @Nullable ResourceLocation emptyIcon, boolean locked) {
            super(container, index, x, y);
            this.armor = armor;
            this.locked = locked;
            if (emptyIcon != null) {
                this.setBackground(InventoryMenu.BLOCK_ATLAS, emptyIcon);
            }
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (locked) {
                return false;
            }
            if (!armor) {
                return true;
            }
            EquipmentSlot type = SLOTS[this.getContainerSlot()];
            return mob == null || stack.canEquip(type, mob);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !locked;
        }

        @Override
        public int getMaxStackSize() {
            return armor ? 1 : 64;
        }
    }
}
