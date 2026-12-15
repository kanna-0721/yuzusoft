package cn.autoforged.yuzusoft.natsume;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * 咖啡机与咖啡馆烤箱共用的熔炉类菜单。
 * 两者都是 {@code AbstractFurnaceBlockEntity}，区别只在配方类型与客户端背景纹理。
 */
public class CafeFurnaceMenu extends AbstractFurnaceMenu {
    private final boolean coffeeMachine;

    /** 客户端构造：与原版 {@code SmokerMenu} 一样使用空容器，等待服务端同步槽位。 */
    public CafeFurnaceMenu(MenuType<CafeFurnaceMenu> menuType, int id, Inventory inventory, boolean coffeeMachine) {
        super(menuType, recipeType(coffeeMachine), RecipeBookType.SMOKER, id, inventory);
        this.coffeeMachine = coffeeMachine;
    }

    /** 服务端构造：直接绑定方块实体的容器与进度数据。 */
    public CafeFurnaceMenu(MenuType<CafeFurnaceMenu> menuType, int id, Inventory inventory,
                           Container container, ContainerData data, boolean coffeeMachine) {
        super(menuType, recipeType(coffeeMachine), RecipeBookType.SMOKER, id, inventory, container, data);
        this.coffeeMachine = coffeeMachine;
    }

    public boolean isCoffeeMachine() {
        return coffeeMachine;
    }

    private static RecipeType<? extends AbstractCookingRecipe> recipeType(boolean coffeeMachine) {
        return coffeeMachine ? RecipeType.SMOKING : CafeRecipes.CAFE_OVEN_TYPE.get();
    }
}
