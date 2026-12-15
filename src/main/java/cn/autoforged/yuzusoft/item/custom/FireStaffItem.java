package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.util.FirePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.extensions.IItemExtension;

/**
 * 火焰法杖（1000 点耐久）：
 * - 右键：消耗 20 点耐久，选定 16 格内视线上的一个目标，使其 7×7 范围铺满火焰；
 * - 左键：不造成近战伤害，只朝视线方向发射火焰弹（消耗 5 点耐久，冷却 0.5 秒）；
 * - 潜行右键：消耗 100 点耐久，在主世界与下界之间来回传送。
 */
public class FireStaffItem extends Item implements IItemExtension {
    private static final int RIGHT_CLICK_COST = 20;
    private static final int LEFT_CLICK_COST = 5;
    private static final int DIMENSION_COST = 100;
    private static final int LEFT_CLICK_COOLDOWN_TICKS = 10;
    private static final int DIMENSION_COOLDOWN_TICKS = 20;
    private static final double TARGET_RANGE = 16.0;

    public FireStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return consumed(stack);
        }
        // 潜行右键：主世界 <-> 下界
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer && switchDimension(serverPlayer)) {
                stack.hurtAndBreak(DIMENSION_COST, player, LivingEntity.getSlotForHand(hand));
                player.getCooldowns().addCooldown(this, DIMENSION_COOLDOWN_TICKS);
                return consumed(stack);
            }
            return InteractionResultHolder.fail(stack);
        }
        // 普通右键：只点燃 16 格内选定目标脚下的 7×7 范围，不发射火焰弹
        LivingEntity target = findTarget(player);
        if (target == null) {
            return InteractionResultHolder.fail(stack);
        }
        FirePlacement.igniteArea(level, target.blockPosition());
        stack.hurtAndBreak(RIGHT_CLICK_COST, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        return consumed(stack);
    }

    /**
     * 右键统一返回 CONSUME_PARTIAL 而不是 SUCCESS：
     * SUCCESS 会让客户端挥臂，挥臂包发回服务端后会触发 {@link #onEntitySwing}，
     * 导致右键误发火焰弹；CONSUME_PARTIAL 只消费本次右键，不挥臂、不进入使用姿态。
     */
    private static InteractionResultHolder<ItemStack> consumed(ItemStack stack) {
        return new InteractionResultHolder<>(InteractionResult.CONSUME_PARTIAL, stack);
    }

    /** 左键（挥动）：朝视线方向发射火焰弹。返回 false 以保留原版挥动动画。 */
    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        if (entity instanceof ServerPlayer player && hand == InteractionHand.MAIN_HAND
                && !player.getCooldowns().isOnCooldown(this)) {
            shootFireball(player);
            stack.hurtAndBreak(LEFT_CLICK_COST, player, LivingEntity.getSlotForHand(hand));
            player.getCooldowns().addCooldown(this, LEFT_CLICK_COOLDOWN_TICKS);
        }
        return false;
    }

    /** 视线 16 格内最近的一个生物目标。 */
    private static LivingEntity findTarget(Player player) {
        Level level = player.level();
        Vec3 from = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 to = from.add(look.scale(TARGET_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, from, to,
                player.getBoundingBox().expandTowards(look.scale(TARGET_RANGE)).inflate(1.0),
                e -> e instanceof LivingEntity && e != player && !e.isSpectator());
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private static void shootFireball(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        SmallFireball fireball = new SmallFireball(level, player, look);
        Vec3 eye = player.getEyePosition();
        // 在视线前方生成，避免火球与自身碰撞立即消散
        fireball.setPos(eye.x + look.x * 1.2, eye.y - 0.2, eye.z + look.z * 1.2);
        level.addFreshEntity(fireball);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * 主世界与下界之间传送：沿用原版传送门的坐标逻辑（8:1 换算、世界边界裁剪），
     * 优先落在最近的已有传送门旁；没有传送门时在附近找一个「两格空气 + 下方实体方块」
     * 的安全落点，不会传进墙里或悬空，也不会生成黑曜石传送门。
     */
    private static boolean switchDimension(ServerPlayer player) {
        ServerLevel current = player.serverLevel();
        // 与原版传送门一致：下界 → 主世界，其它任何维度（含模组维度）→ 下界
        ServerLevel target = player.getServer() == null ? null : player.getServer().getLevel(
                current.dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER);
        if (target == null) {
            return false;
        }

        double scale = DimensionType.getTeleportationScale(current.dimensionType(), target.dimensionType());
        WorldBorder border = target.getWorldBorder();
        BlockPos exit = border.clampToBounds(player.getX() * scale, player.getY(), player.getZ() * scale);
        boolean toNether = target.dimension() == Level.NETHER;

        Vec3 destination;
        var portal = target.getPortalForcer().findClosestPortalPosition(exit, toNether, border);
        if (portal.isPresent()) {
            BlockPos pos = portal.get();
            destination = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        } else {
            BlockPos safe = findSafeSpot(target, exit);
            if (safe == null) {
                return false;
            }
            destination = new Vec3(safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5);
        }

        player.changeDimension(new DimensionTransition(target, destination, player.getDeltaMovement(),
                player.getYRot(), player.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND));
        return true;
    }

    /** 在目标坐标附近寻找可站立的落点（先 16 格，找不到再扩到 32 格）；找不到返回 null。 */
    private static BlockPos findSafeSpot(ServerLevel level, BlockPos center) {
        BlockPos found = findSafeSpot(level, center, 16);
        return found != null ? found : findSafeSpot(level, center, 32);
    }

    private static BlockPos findSafeSpot(ServerLevel level, BlockPos center, int radius) {
        int ceiling = level.getMinBuildHeight() + level.getLogicalHeight();
        int maxY = Math.min(level.getMaxBuildHeight() - 2, ceiling - 2);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (BlockPos spiral : BlockPos.spiralAround(center, radius, Direction.EAST, Direction.SOUTH)) {
            // 未加载区块的高度图是空的，getHeight 会返回世界最低点，导致永远找不到落点；
            // 先强制加载该列所在区块（与走传送门时加载目标区块的行为一致）。
            level.getChunk(spiral.getX() >> 4, spiral.getZ() >> 4);
            int top = Math.min(maxY, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    spiral.getX(), spiral.getZ()));
            for (int y = top; y > level.getMinBuildHeight() + 1; y--) {
                cursor.set(spiral.getX(), y, spiral.getZ());
                if (!passable(level, cursor) || !passable(level, cursor.above())) {
                    continue;
                }
                BlockPos below = cursor.below();
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    return cursor.immutable();
                }
            }
        }
        return null;
    }

    /** 空气或水都算可通过：落点在水里时玩家可以游上去，总比传送失败好。 */
    private static boolean passable(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.WATER);
    }
}
