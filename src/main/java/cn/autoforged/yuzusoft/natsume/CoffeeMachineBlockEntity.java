package cn.autoforged.yuzusoft.natsume;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CoffeeMachineBlockEntity extends AbstractFurnaceBlockEntity {
    public CoffeeMachineBlockEntity(BlockPos pos, BlockState state) {
        super(CafeBlockEntities.COFFEE_MACHINE.get(), pos, state, RecipeType.SMOKING);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.yuzusoft.coffee_machine");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new CafeFurnaceMenu(CafeMenus.COFFEE_MACHINE_MENU.get(), id, inventory, this, this.dataAccess, true);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) {
            // 咖啡机只负责烘焙咖啡豆；咖啡瓶加糖是工作台配方
            return stack.is(CafeItems.COFFEE_BEANS.get());
        }
        if (slot == 1) {
            return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
        }
        return super.canPlaceItem(slot, stack);
    }

    @Override
    protected int getBurnDuration(ItemStack stack) {
        // 燃料消耗减半：单个燃料的燃烧时长翻倍
        return super.getBurnDuration(stack) * 2;
    }
}
