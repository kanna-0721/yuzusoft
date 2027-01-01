package cn.autoforged.yuzusoft.natsume;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;

/** 咖啡馆烤箱的熔炉类菜单（配方类型为 {@code yuzusoft:oven}）。 */
public class CafeFurnaceMenu extends AbstractFurnaceMenu {

    /** 客户端构造：与原版 {@code SmokerMenu} 一样使用空容器，等待服务端同步槽位。 */
    public CafeFurnaceMenu(MenuType<CafeFurnaceMenu> menuType, int id, Inventory inventory) {
        super(menuType, CafeRecipes.CAFE_OVEN_TYPE.get(), RecipeBookType.SMOKER, id, inventory);
    }

    /** 服务端构造：直接绑定方块实体的容器与进度数据。 */
    public CafeFurnaceMenu(MenuType<CafeFurnaceMenu> menuType, int id, Inventory inventory,
                           Container container, ContainerData data) {
        super(menuType, CafeRecipes.CAFE_OVEN_TYPE.get(), RecipeBookType.SMOKER, id, inventory, container, data);
    }
}
