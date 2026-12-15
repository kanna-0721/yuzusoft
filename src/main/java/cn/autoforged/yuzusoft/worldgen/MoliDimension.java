package cn.autoforged.yuzusoft.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 「茉地」维度常量。维度数据由 {@code data/yuzusoft/dimension/moli.json} 定义，
 * 生成器为 noise（复制原版末地，仅把末地石换成石砖）。
 */
public final class MoliDimension {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("yuzusoft", "moli"));

    /** 到访平台中心（与原版末地 / 末地传送门到达点一致）。 */
    public static final BlockPos ARRIVAL_POS = new BlockPos(100, 49, 0);

    /** 中央岛上的茉影龙首次生成点。 */
    public static final Vec3 BOSS_SPAWN = new Vec3(0.5, 70.0, 0.5);

    private MoliDimension() {
    }
}
