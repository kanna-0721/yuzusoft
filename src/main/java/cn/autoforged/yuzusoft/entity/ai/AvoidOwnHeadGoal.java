package cn.autoforged.yuzusoft.entity.ai;

import java.util.EnumSet;

import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 远离「自己的头颅」：只对与自己对应的那一种头颅生效。
 * <p>
 * 触发来源有两种：
 * <ol>
 *     <li>世界中摆放着的对应头颅方块；</li>
 *     <li>附近玩家主手或副手拿着对应头颅方块。</li>
 * </ol>
 * 例如宁宁（{@code MobSkullType.NENE}）只会远离宁宁的头，不会远离茉子的头。
 */
public class AvoidOwnHeadGoal extends Goal {
    /** 侦测半径（格），世界方块与玩家通用。 */
    private static final double DETECT_RADIUS = 16.0D;
    /** 方块扫描的垂直半径（格）。 */
    private static final int DETECT_VERTICAL_RANGE = 4;
    /** 逃跑目的地相对威胁点的距离（格）。 */
    private static final double FLEE_DISTANCE = 8.0D;
    /** 逃跑移动速度：正常行走速度（属性倍率 1.0）的 1.5 倍。 */
    private static final double FLEE_SPEED = 1.5D;
    /** 两次扫描之间的间隔（tick）。 */
    private static final int SCAN_INTERVAL = 20;

    private final Mob mob;
    private final Item headItem;
    private final Block headBlock;

    private int scanCooldown;
    /** 当前的威胁位置：头颅方块或拿头玩家的位置。 */
    private Vec3 threatPos;
    /** 引发威胁的玩家（威胁来自方块时为 null）。 */
    private Player threatPlayer;

    public AvoidOwnHeadGoal(Mob mob, MobSkullType type) {
        this.mob = mob;
        this.headItem = ModItems.headItem(type).get();
        this.headBlock = ModBlocks.head(type).get();
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.scanCooldown > 0) {
            this.scanCooldown--;
            return this.hasThreat();
        }
        this.scanCooldown = SCAN_INTERVAL + this.mob.getRandom().nextInt(SCAN_INTERVAL);
        this.scanThreats();
        return this.hasThreat();
    }

    @Override
    public boolean canContinueToUse() {
        if (this.scanCooldown > 0) {
            this.scanCooldown--;
            return this.hasThreat();
        }
        this.scanCooldown = SCAN_INTERVAL + this.mob.getRandom().nextInt(SCAN_INTERVAL);
        this.scanThreats();
        return this.hasThreat();
    }

    @Override
    public void start() {
        // 逃跑即弃战：清掉攻击目标，让优先级更高的攻击 goal 立刻结束，
        // 避免它继续占用 MOVE 旗标把逃跑 goal 压回去。
        this.mob.setTarget(null);
        this.pathAwayFromThreat();
    }

    @Override
    public void tick() {
        if (this.mob.getNavigation().isDone()) {
            this.pathAwayFromThreat();
        }
    }

    @Override
    public void stop() {
        this.threatPos = null;
        this.threatPlayer = null;
        this.mob.getNavigation().stop();
    }

    /** 缓存的威胁是否仍然有效（玩家还可能移动或放下头颅，方块还可能被破坏）。 */
    private boolean hasThreat() {
        if (this.threatPlayer != null) {
            return this.threatPlayer.isAlive()
                    && this.threatPlayer.level() == this.mob.level()
                    && this.isHoldingHead(this.threatPlayer)
                    && this.mob.distanceToSqr(this.threatPlayer) <= DETECT_RADIUS * DETECT_RADIUS;
        }
        if (this.threatPos != null) {
            BlockPos pos = BlockPos.containing(this.threatPos);
            return this.mob.level().getBlockState(pos).is(this.headBlock)
                    && this.mob.position().distanceToSqr(this.threatPos) <= DETECT_RADIUS * DETECT_RADIUS;
        }
        return false;
    }

    private boolean isHoldingHead(Player player) {
        return player.getMainHandItem().is(this.headItem) || player.getOffhandItem().is(this.headItem);
    }

    /** 重新扫描附近拿头的玩家与已摆放的同款头颅方块，取最近的一个作为威胁。 */
    private void scanThreats() {
        this.threatPlayer = null;
        this.threatPos = null;
        double bestDistanceSqr = DETECT_RADIUS * DETECT_RADIUS;

        AABB area = this.mob.getBoundingBox().inflate(DETECT_RADIUS);
        for (Player player : this.mob.level().getEntitiesOfClass(Player.class, area, Player::isAlive)) {
            if (!this.isHoldingHead(player)) {
                continue;
            }
            double distanceSqr = this.mob.distanceToSqr(player);
            if (distanceSqr <= bestDistanceSqr) {
                bestDistanceSqr = distanceSqr;
                this.threatPos = player.position();
                this.threatPlayer = player;
            }
        }

        BlockPos origin = this.mob.blockPosition();
        BlockPos min = origin.offset(-(int) DETECT_RADIUS, -DETECT_VERTICAL_RANGE, -(int) DETECT_RADIUS);
        BlockPos max = origin.offset((int) DETECT_RADIUS, DETECT_VERTICAL_RANGE, (int) DETECT_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!this.mob.level().getBlockState(pos).is(this.headBlock)) {
                continue;
            }
            Vec3 center = Vec3.atCenterOf(pos);
            double distanceSqr = this.mob.position().distanceToSqr(center);
            if (distanceSqr <= bestDistanceSqr) {
                bestDistanceSqr = distanceSqr;
                this.threatPos = center;
                this.threatPlayer = null;
            }
        }
    }

    private void pathAwayFromThreat() {
        if (this.threatPos == null) {
            return;
        }
        Vec3 away = new Vec3(
                this.mob.getX() - this.threatPos.x,
                0.0D,
                this.mob.getZ() - this.threatPos.z);
        if (away.lengthSqr() < 1.0E-4D) {
            double angle = this.mob.getRandom().nextDouble() * (Math.PI * 2.0D);
            away = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        }
        Vec3 target = this.mob.position().add(away.normalize().scale(FLEE_DISTANCE));
        this.mob.getNavigation().moveTo(target.x, target.y, target.z, FLEE_SPEED);
    }
}
