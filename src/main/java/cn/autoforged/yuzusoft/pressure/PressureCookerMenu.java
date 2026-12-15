package cn.autoforged.yuzusoft.pressure;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;

/** 高压锅 GUI 菜单：槽位与熔炉完全一致，配方类型换成高压锅专属。 */
public class PressureCookerMenu extends AbstractFurnaceMenu {
    /** 客户端构造。 */
    public PressureCookerMenu(MenuType<PressureCookerMenu> menuType, int id, Inventory inventory, boolean unused) {
        super(menuType, PressureRecipes.PRESSURE_COOKING_TYPE.get(), RecipeBookType.FURNACE, id, inventory);
    }

    /** 服务端构造。 */
    public PressureCookerMenu(MenuType<PressureCookerMenu> menuType, int id, Inventory inventory,
                              Container container, ContainerData data, boolean unused) {
        super(menuType, PressureRecipes.PRESSURE_COOKING_TYPE.get(), RecipeBookType.FURNACE, id, inventory, container, data);
    }
}
