package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CafeMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, CycloneSwordMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<CafeFurnaceMenu>> CAFE_OVEN_MENU =
            MENUS.register("cafe_oven", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> openClientMenu(id, inventory)));

    /** 经方法间接取自身延迟注册项，避免静态初始化器自引用。 */
    private static CafeFurnaceMenu openClientMenu(int id, Inventory inventory) {
        return new CafeFurnaceMenu(CAFE_OVEN_MENU.get(), id, inventory);
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private CafeMenus() {}
}
