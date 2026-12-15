package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 高压锅方块实体：沿用原版熔炉的烧炼 / 容器逻辑，差异有两点：
 * <ul>
 *   <li>只允许放入带 {@link DataComponents#FOOD} 的食物；</li>
 *   <li>被红石信号充能时，每 tick 把燃烧时间补满，从而「无需燃料」持续工作
 *       （原版只在 {@code isLit()} 为假时才消耗燃料槽）。</li>
 * </ul>
 */
public class PressureCookerBlockEntity extends AbstractFurnaceBlockEntity {
    public PressureCookerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRESSURE_COOKER_ENTITY.get(), pos, state, PressureRecipes.PRESSURE_COOKING_TYPE.get());
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.yuzusoft.pressure_cooker");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PressureCookerMenu(PressureMenus.PRESSURE_COOKER_MENU.get(), id, inventory, this, this.dataAccess, false);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) {
            // 只能烧制食物：非食物不允许放进输入槽（配方类型也额外限制了可烧炼项）
            return stack.has(DataComponents.FOOD);
        }
        return super.canPlaceItem(slot, stack);
    }

    /** 服务端 tick：红石充能时补满燃烧时间，再交给原版熔炉逻辑。 */
    public static void serverTick(Level level, BlockPos pos, BlockState state, PressureCookerBlockEntity entity) {
        if (level.hasNeighborSignal(pos)) {
            // dataAccess: 0 = 当前燃烧时间，1 = 本次燃烧总时长。
            // 每 tick 重置为 >0，isLit() 恒为真，原版逻辑就不会去消耗燃料槽。
            entity.dataAccess.set(0, 20);
            entity.dataAccess.set(1, 40);
        }
        AbstractFurnaceBlockEntity.serverTick(level, pos, state, entity);
    }
}
