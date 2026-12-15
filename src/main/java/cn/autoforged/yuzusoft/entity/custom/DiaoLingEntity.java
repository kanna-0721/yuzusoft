package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;

/**
 * 凋绫：原版凋零（WitherBoss）的第二个柚子社变种 BOSS，由 4 个绿宝石块 + 3 个丛雨的头召唤
 * （见 {@link DiaoLingSummoner}）。
 * <p>
 * 直接继承 {@link WitherBoss}，血量 / 飞行 / 拆方块 / BOSS 血条 / 不死期等行为与原版凋零一致。
 * 差异：
 * <ul>
 *   <li>音效：空闲 / 受伤 / 死亡换成丛雨的音效；</li>
 *   <li>投掷物：三个头射出的凋零头颅被 {@code DiaoNingEvents} 替换成 {@link MurasameHeadProjectileEntity}
 *       （爆炸强度与原版凋零头颅一致，但不施加任何 debuff）；</li>
 *   <li>光照：亮度 ≤ 12 时无敌，亮度 ≥ 13 或自身发光时正常受伤；</li>
 *   <li>光灵箭：命中时绕过亮度免疫，造成原伤害的 2 倍；血量过半后也不会被凋零的弹箭判定免疫；</li>
 *   <li>索敌：不把丛雨与幽灵丛雨当作攻击目标；对亡灵生物则主动索敌
 *       （原版凋零本会忽略亡灵）。</li>
 *   <li>召唤：每 30 秒在身边合法地面召唤 3 只幽灵丛雨（附近最多 9 只）；</li>
 *   <li>掉落：一颗「丛雨之星」（用于合成丛雨信标）。</li>
 * </ul>
 */
public class DiaoLingEntity extends WitherBoss {
    /** 亮度大于 12 时破防；因此 13 是最低可正常受伤的亮度。 */
    public static final int VULNERABLE_LIGHT_LEVEL = 13;
    /** 召唤间隔：30 秒 = 600 tick。 */
    private static final int SUMMON_INTERVAL = 600;
    private static final int SUMMON_COUNT = 3;
    /** 附近的幽灵丛雨上限，避免长期战斗无限堆积。 */
    private static final int GHOST_LIMIT = 9;
    private static final double GHOST_LIMIT_RADIUS = 32.0D;
    private static final double SUMMON_MIN_RADIUS = 3.0D;
    private static final double SUMMON_MAX_RADIUS = 8.0D;
    private static final int SUMMON_POSITION_ATTEMPTS = 8;
    /** 3D 取样时从凋绫自身高度向下扫描的深度（洞穴 / 有顶棚的决斗场也能在它身边落脚）。 */
    private static final int SUMMON_SCAN_DEPTH = 12;
    /** 标记：只有凋绫召唤的幽灵才占用上限，避免自然刷出的幽灵把 9 个名额占满。 */
    private static final String SUMMONED_TAG = "DiaoLingSummoned";

    private int summonCooldown = SUMMON_INTERVAL;

    public DiaoLingEntity(EntityType<? extends DiaoLingEntity> entityType, Level level) {
        super(entityType, level);
        // 原版凋零把亡灵列入 wither_friends 标签，因而永不主动索敌；
        // 这里补一条只针对亡灵的目标 goal（优先级排在原版目标之后）。
        // 主头会随 getTarget() 开火；两侧头仍沿用原版硬编码的索敌条件，不会自动锁亡灵。
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 0, false, false,
                target -> target.getType().is(EntityTypeTags.UNDEAD)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GUARDIAN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.GUARDIAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GUARDIAN_DEATH.get();
    }

    /**
     * 只放过丛雨与幽灵丛雨：原版凋零的索敌、被激怒与两侧头自动锁敌都会经
     * {@code TargetingConditions.test} 调用本方法，因此一处即可全部挡掉。
     */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !isMurasameSide(target) && super.canAttack(target);
    }

    private static boolean isMurasameSide(LivingEntity target) {
        return target.getType() == ModEntities.GUARDIAN.get()
                || target.getType() == ModEntities.GHOST_MURASAME.get();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return super.hurt(source, amount);
        }
        // 光灵箭：绕过亮度免疫，造成原伤害的 2 倍。
        if (GhostMurasameEntity.isBanishingArrow(source)) {
            this.invulnerableTime = 0;
            // 血量 ≤ 一半时原版凋零会把所有箭矢（AbstractArrow）直接弹开；
            // 把伤害源的直接实体换成攻击者，让光灵箭的双倍伤害始终生效。
            DamageSource effective = this.isArrowDeflected(source)
                    ? new DamageSource(source.typeHolder(), source.getEntity(), source.getEntity())
                    : source;
            return super.hurt(effective, amount * 2.0F);
        }
        // 亮度 ≤ 12 时无敌；亮度 ≥ 13 或自身发光时正常受伤。
        if (this.isImmuneToDamage()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    public boolean isImmuneToDamage() {
        if (this.hasEffect(MobEffects.GLOWING)) {
            return false;
        }
        return this.level().getMaxLocalRawBrightness(this.blockPosition()) < VULNERABLE_LIGHT_LEVEL;
    }

    /** 血量 ≤ 一半（{@code isPowered()}）后，原版凋零会把所有箭矢直接弹开。 */
    private boolean isArrowDeflected(DamageSource source) {
        return this.isPowered() && source.getDirectEntity() instanceof AbstractArrow;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // 不死期（召唤动画）内不召唤幽灵。
        if (this.level().isClientSide() || !this.isAlive() || this.getInvulnerableTicks() > 0) {
            return;
        }
        if (--this.summonCooldown > 0) {
            return;
        }
        this.summonCooldown = SUMMON_INTERVAL;
        this.summonGhosts();
    }

    /**
     * 掉落一颗「丛雨之星」（用于合成丛雨信标，对应原版下界之星的位置）。
     * 不调用 super，因此不再掉落原版凋零的下界之星。
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        ItemEntity itemEntity = this.spawnAtLocation(new ItemStack(ModItems.MURASAME_STAR.get()));
        if (itemEntity != null) {
            itemEntity.setExtendedLifetime();
        }
    }

    /** 在附近合法地面召唤幽灵丛雨，并让它们与凋绫锁定同一个目标。 */
    private void summonGhosts() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int nearby = 0;
        for (GhostMurasameEntity candidate : serverLevel.getEntitiesOfClass(
                GhostMurasameEntity.class, this.getBoundingBox().inflate(GHOST_LIMIT_RADIUS))) {
            if (candidate.getPersistentData().getBoolean(SUMMONED_TAG)) {
                nearby++;
            }
        }
        if (nearby >= GHOST_LIMIT) {
            return;
        }
        int count = Math.min(SUMMON_COUNT, GHOST_LIMIT - nearby);
        for (int i = 0; i < count; i++) {
            BlockPos pos = this.findSummonPos(serverLevel);
            if (pos == null) {
                continue;
            }
            GhostMurasameEntity ghost = ModEntities.GHOST_MURASAME.get().create(serverLevel);
            if (ghost == null) {
                continue;
            }
            ghost.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, this.getYRot(), 0.0F);
            ghost.finalizeSpawn(serverLevel,
                    serverLevel.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
            ghost.setPersistenceRequired();
            ghost.getPersistentData().putBoolean(SUMMONED_TAG, true);
            ghost.setTarget(this.getTarget());
            serverLevel.addFreshEntity(ghost);
        }
    }

    /**
     * 先以凋绫自身高度为基准做 3D 取样（水平 3~8 格、从自身高度向下最多
     * {@link #SUMMON_SCAN_DEPTH} 格），因此洞穴、有顶棚的决斗场、悬空战斗时也能在它身边找到落脚点；
     * 全部落空时再退回地表高度图版本。
     */
    @Nullable
    private BlockPos findSummonPos(ServerLevel serverLevel) {
        for (int attempt = 0; attempt < SUMMON_POSITION_ATTEMPTS; attempt++) {
            double angle = this.random.nextDouble() * (Math.PI * 2.0D);
            double radius = SUMMON_MIN_RADIUS
                    + this.random.nextDouble() * (SUMMON_MAX_RADIUS - SUMMON_MIN_RADIUS);
            int x = Mth.floor(this.getX() + Math.cos(angle) * radius);
            int z = Mth.floor(this.getZ() + Math.sin(angle) * radius);
            int topY = Math.min(Mth.floor(this.getY()) + 2, serverLevel.getMaxBuildHeight() - 1);
            int bottomY = Math.max(topY - SUMMON_SCAN_DEPTH, serverLevel.getMinBuildHeight() + 1);
            for (int y = topY; y >= bottomY; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (isValidSummonPos(serverLevel, pos)) {
                    return pos;
                }
            }
        }
        return findSurfaceSummonPos(serverLevel);
    }

    /** 合法落脚点：下方是完整实心面，当前格与上方格没有碰撞体也没有流体。 */
    private static boolean isValidSummonPos(ServerLevel serverLevel, BlockPos pos) {
        if (!serverLevel.hasChunkAt(pos)) {
            return false;
        }
        BlockPos below = pos.below();
        if (!serverLevel.getBlockState(below).isFaceSturdy(serverLevel, below, Direction.UP)) {
            return false;
        }
        return isFreeSpace(serverLevel, pos) && isFreeSpace(serverLevel, pos.above());
    }

    /** 可站立空间：无流体、无碰撞体（放过高草、雪层等薄片也能站）。 */
    private static boolean isFreeSpace(ServerLevel serverLevel, BlockPos pos) {
        if (!serverLevel.getFluidState(pos).isEmpty()) {
            return false;
        }
        return serverLevel.getBlockState(pos).getCollisionShape(serverLevel, pos).isEmpty();
    }

    /** 兜底：地表高度图版本（凋绫悬在高空、向下扫描全部落空时，仍能落到附近的地表）。 */
    @Nullable
    private BlockPos findSurfaceSummonPos(ServerLevel serverLevel) {
        for (int attempt = 0; attempt < SUMMON_POSITION_ATTEMPTS; attempt++) {
            double angle = this.random.nextDouble() * (Math.PI * 2.0D);
            double radius = SUMMON_MIN_RADIUS
                    + this.random.nextDouble() * (SUMMON_MAX_RADIUS - SUMMON_MIN_RADIUS);
            int x = Mth.floor(this.getX() + Math.cos(angle) * radius);
            int z = Mth.floor(this.getZ() + Math.sin(angle) * radius);
            int y = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= serverLevel.getMinBuildHeight() || y >= serverLevel.getMaxBuildHeight() - 1) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (isValidSummonPos(serverLevel, pos)) {
                return pos;
            }
        }
        return null;
    }
}
