package cn.autoforged.yuzusoft.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** 范围铺火工具：星河辉耶与火焰法杖共用。 */
public final class FirePlacement {
    private FirePlacement() {
    }

    /**
     * 以 center 为中心铺设 7×7（y -1..+1）的普通火焰。
     * 只落在「可替换方块 + 下方有实体支撑」的位置，避免火焰悬空或替换重要方块。
     */
    public static void igniteArea(Level level, BlockPos center) {
        if (level.isClientSide) {
            return;
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.getBlockState(pos).canBeReplaced()) {
                        continue;
                    }
                    BlockPos below = pos.below();
                    if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                        continue;
                    }
                    BlockState fire = BaseFireBlock.getState(level, pos);
                    level.setBlock(pos, fire, 11);
                }
            }
        }
    }
}
