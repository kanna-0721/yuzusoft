package cn.autoforged.yuzusoft.block.custom;

import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.worldgen.MoliDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * 茉地传送门方块。继承原版 {@link EndPortalBlock}（NeoForge 要求登记进
 * {@code BlockEntityType.END_PORTAL} 的方块必须继承它），保留原版的 3×3 传送面、
 * 烟雾粒子与 {@code TheEndPortalBlockEntity} 渲染，只把目的地改为「茉地」：
 * <ul>
 *   <li>其他维度 → 茉地 (100, 49, 0) 到访平台，并自动建出返回门；</li>
 *   <li>茉地 → 主世界（玩家走重生点，其他实体走世界出生点）。</li>
 * </ul>
 */
public class MoliPortalBlock extends EndPortalBlock {

    /** 返回门所在平面：到达平台东侧（+X）两格，玩家到达时面朝西，转身即可返回。 */
    private static final int RETURN_PORTAL_X = MoliDimension.ARRIVAL_POS.getX() + 2;
    private static final int RETURN_PORTAL_MIN_Y = MoliDimension.ARRIVAL_POS.getY() + 1;
    private static final int RETURN_PORTAL_MAX_Y = MoliDimension.ARRIVAL_POS.getY() + 3;
    private static final int RETURN_PORTAL_MIN_Z = MoliDimension.ARRIVAL_POS.getZ() - 1;
    private static final int RETURN_PORTAL_MAX_Z = MoliDimension.ARRIVAL_POS.getZ() + 1;

    public MoliPortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        boolean fromMoli = level.dimension().equals(MoliDimension.LEVEL);
        ResourceKey<Level> targetKey = fromMoli ? Level.OVERWORLD : MoliDimension.LEVEL;
        ServerLevel destination = level.getServer().getLevel(targetKey);
        if (destination == null) {
            return null;
        }

        if (fromMoli) {
            if (entity instanceof ServerPlayer serverPlayer) {
                return serverPlayer.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
            }
            Vec3 spawn = entity.adjustSpawnLocation(destination, destination.getSharedSpawnPos()).getBottomCenter();
            return new DimensionTransition(destination, spawn, entity.getDeltaMovement(), entity.getYRot(),
                    entity.getXRot(),
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }

        Vec3 arrival = ServerLevel.END_SPAWN_POINT.getBottomCenter();
        EndPlatformFeature.createEndPlatform(destination, BlockPos.containing(arrival).below(), true);
        if (entity instanceof ServerPlayer) {
            arrival = arrival.subtract(0.0, 1.0, 0.0);
        }
        buildReturnPortal(destination);
        return new DimensionTransition(destination, arrival, entity.getDeltaMovement(), Direction.WEST.toYRot(),
                entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** 在到达平台东侧建一面 3×3 的返回门（只替换空气，避免破坏已有地形）。 */
    public static void buildReturnPortal(ServerLevel level) {
        var portal = ModBlocks.MOLI_PORTAL.get().defaultBlockState();
        for (int y = RETURN_PORTAL_MIN_Y; y <= RETURN_PORTAL_MAX_Y; y++) {
            for (int z = RETURN_PORTAL_MIN_Z; z <= RETURN_PORTAL_MAX_Z; z++) {
                BlockPos pos = new BlockPos(RETURN_PORTAL_X, y, z);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, portal, 3);
                }
            }
        }
    }

    /** 与末地传送门一致的硬度/抗性（不可破坏）。 */
    public static BlockBehaviour.Properties createProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL);
    }
}
