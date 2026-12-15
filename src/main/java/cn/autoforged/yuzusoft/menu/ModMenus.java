package cn.autoforged.yuzusoft.menu;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CycloneSwordMod.MODID);

    /** 生物装备栏菜单：额外数据为生物实体 id。 */
    public static final DeferredHolder<MenuType<?>, MenuType<MobArmorMenu>> MOB_ARMOR =
            MENUS.register("mob_armor",
                    () -> IMenuTypeExtension.create(
                            (containerId, playerInventory, buffer) ->
                                    new MobArmorMenu(containerId, playerInventory, buffer.readVarInt())));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
