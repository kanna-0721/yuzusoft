package cn.autoforged.yuzusoft.natsume;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CafeOvenBlockEntity extends AbstractFurnaceBlockEntity {
    public CafeOvenBlockEntity(net.minecraft.core.BlockPos pos, BlockState state) {
        // 使用专属配方类型：其 cookingtime 已设为原版烟熏炉的 1/5，实现 5 倍速烧炼
        super(CafeBlockEntities.CAFE_OVEN.get(), pos, state, CafeRecipes.CAFE_OVEN_TYPE.get());
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.yuzusoft.cafe_oven");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new CafeFurnaceMenu(CafeMenus.CAFE_OVEN_MENU.get(), id, inventory, this, this.dataAccess, false);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) {
            return stack.is(net.minecraft.world.item.Items.BREAD) || stack.is(net.minecraft.world.item.Items.CAKE);
        }
        return super.canPlaceItem(slot, stack);
    }
}
