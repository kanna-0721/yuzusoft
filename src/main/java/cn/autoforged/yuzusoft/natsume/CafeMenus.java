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

    public static final DeferredHolder<MenuType<?>, MenuType<CafeFurnaceMenu>> COFFEE_MACHINE_MENU =
            MENUS.register("coffee_machine", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> openClientMenu(true, id, inventory)));
    public static final DeferredHolder<MenuType<?>, MenuType<CafeFurnaceMenu>> CAFE_OVEN_MENU =
            MENUS.register("cafe_oven", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> openClientMenu(false, id, inventory)));

    private static CafeFurnaceMenu openClientMenu(boolean coffeeMachine, int id, Inventory inventory) {
        return new CafeFurnaceMenu(coffeeMachine ? COFFEE_MACHINE_MENU.get() : CAFE_OVEN_MENU.get(),
                id, inventory, coffeeMachine);
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private CafeMenus() {}
}
