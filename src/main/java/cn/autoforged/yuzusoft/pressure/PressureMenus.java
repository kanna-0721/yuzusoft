package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PressureMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, CycloneSwordMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<PressureCookerMenu>> PRESSURE_COOKER_MENU =
            MENUS.register("pressure_cooker", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> openClientMenu(id, inventory)));

    private static PressureCookerMenu openClientMenu(int id, Inventory inventory) {
        return new PressureCookerMenu(PRESSURE_COOKER_MENU.get(), id, inventory, false);
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private PressureMenus() {}
}
