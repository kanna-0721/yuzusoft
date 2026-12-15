package cn.autoforged.yuzusoft.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * 召唤物安全落点工具：玩家 / 芳乃等「召唤系」共用的落点搜索。
 * <p>
 * 不能直接把召唤物放在召唤者的坐标上：召唤者坐在矿车 / 船里时，它的 Y 是骑乘挂点，
 * 例如芳乃 {@code ridingOffset(-0.6F)} 叠加矿车 {@code passengerAttachments(0.1875)}，
 * 实际会落到轨道表面以下约 0.35 格。照抄这个 Y 会让 1.8 格高的召唤物下半身埋进地面，
 * 眼睛仍在空气中（窒息判定只看眼睛高度，所以不掉血），但碰撞箱与实心方块相交导致无法移动。
 * <p>
 * 这里以方块格为单位搜索：脚下必须有可站立的支撑，且整个碰撞箱不与方块相交。
 * 会先尝试召唤者当前所在格（向上/下扫描，适配 1 格宽的矿车隧道），再在半径内随机取点。
 */
public final class SummonPlacement {
    /** 半径内随机取点的次数。 */
    private static final int RANDOM_ATTEMPTS = 32;
    /** 以召唤者所在格为基准的上下扫描格数。 */
    private static final int VERTICAL_SCAN = 2;

    private SummonPlacement() {
    }

    /**
     * 把 {@code summoned} 移动到 {@code source} 附近的安全落点。
     *
     * @return 是否找到安全位置（找到时 {@code summoned} 已被移动到该位置）
     */
    public static boolean placeNear(ServerLevel level, Entity source, Entity summoned,
                                    double minRadius, double maxRadius) {
        BlockPos origin = source.blockPosition();
        for (int attempt = 0; attempt <= RANDOM_ATTEMPTS; attempt++) {
            int x;
            int z;
            if (attempt == 0) {
                // 先试召唤者当前格：骑乘下沉或 1 格宽隧道里，旁边通常没有空位
                x = origin.getX();
                z = origin.getZ();
            } else {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = minRadius
                        + level.random.nextDouble() * Math.max(0.0D, maxRadius - minRadius);
                x = Mth.floor(source.getX() + Math.cos(angle) * radius);
                z = Mth.floor(source.getZ() + Math.sin(angle) * radius);
            }
            for (int dy = VERTICAL_SCAN; dy >= -VERTICAL_SCAN; dy--) {
                BlockPos pos = new BlockPos(x, origin.getY() + dy, z);
                if (!level.hasChunkAt(pos)) {
                    continue;
                }
                BlockPos below = pos.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    continue;
                }
                summoned.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                        level.random.nextFloat() * 360.0F, 0.0F);
                if (level.noCollision(summoned)) {
                    return true;
                }
            }
        }
        return false;
    }
}
