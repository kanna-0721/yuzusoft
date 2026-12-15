package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;

import javax.annotation.Nullable;

/**
 * 凋绫的召唤结构检测：与原版凋零完全一样的金字塔形状
 * （顶排 3 个丛雨的头 + 中排 3 个绿宝石块 + 底排中间 1 个绿宝石块、两侧留空）。
 * <pre>
 *   ^^^   3 个丛雨的头
 *   ###   3 个绿宝石块
 *   ~#~   中间 1 个绿宝石块，左右必须是空气
 * </pre>
 * 由 {@link cn.autoforged.yuzusoft.block.custom.MobHeadBlock#setPlacedBy} 在放置丛雨的头时触发。
 */
public final class DiaoLingSummoner {
    @Nullable
    private static BlockPattern pattern;

    private DiaoLingSummoner() {
    }

    public static void checkSpawn(Level level, BlockPos pos) {
        if (level.isClientSide() || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        if (pos.getY() < level.getMinBuildHeight() + 2) {
            return;
        }
        BlockPattern.BlockPatternMatch match = getOrCreatePattern().find(level, pos);
        if (match == null) {
            return;
        }
        DiaoLingEntity boss = ModEntities.DIAO_LING.get().create(level);
        if (boss == null) {
            return;
        }

        CarvedPumpkinBlock.clearPatternBlocks(level, match);
        BlockPos spawnPos = match.getBlock(1, 2, 0).getPos();
        float yaw = match.getForwards().getAxis() == Direction.Axis.X ? 0.0F : 90.0F;
        boss.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY() + 0.55D, spawnPos.getZ() + 0.5D, yaw, 0.0F);
        boss.yBodyRot = yaw;
        boss.makeInvulnerable();

        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(50.0D))) {
            CriteriaTriggers.SUMMONED_ENTITY.trigger(player, boss);
        }
        level.addFreshEntity(boss);
        CarvedPumpkinBlock.updatePatternBlocks(level, match);
    }

    private static BlockPattern getOrCreatePattern() {
        if (pattern == null) {
            pattern = BlockPatternBuilder.start()
                    .aisle("^^^", "###", "~#~")
                    .where('#', block -> block.getState().is(Blocks.EMERALD_BLOCK))
                    .where('^', BlockInWorld.hasState(
                            BlockStatePredicate.forBlock(ModBlocks.head(MobSkullType.MURASAME).get())))
                    .where('~', block -> block.getState().isAir())
                    .build();
        }
        return pattern;
    }
}
