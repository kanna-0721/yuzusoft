package cn.autoforged.yuzusoft.menu;

import cn.autoforged.yuzusoft.block.ModBlocks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;

/**
 * 丛雨信标的界面：完全复用原版信标界面（付款 / 效果选择 / 等级显示）。
 * 唯一差异是 {@link #stillValid}：原版只认 {@code minecraft:beacon}，
 * 放在丛雨信标上会每个 tick 判定失效并关屏。
 * <p>
 * 服务端打开的是本类；客户端收到的是原版 {@code MenuType.BEACON}，
 * 由原版 {@link BeaconMenu} + {@code BeaconScreen} 负责显示，因此这里不需要客户端构造器。
 */
public class MurasameBeaconMenu extends BeaconMenu {
    private final ContainerLevelAccess access;

    public MurasameBeaconMenu(int containerId, Inventory playerInventory,
                              ContainerData beaconData, ContainerLevelAccess access) {
        super(containerId, playerInventory, beaconData, access);
        this.access = access;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.MURASAME_BEACON.get());
    }
}
