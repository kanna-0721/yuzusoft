package cn.autoforged.yuzusoft.entity.custom;

import java.util.EnumSet;

import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 幽灵丛雨：丛雨的怪物变种。
 * <p>
 * 外观、音效与核心属性全部复用丛雨（{@link GuardianEntity}），
 * 在此基础上保留原「幽灵」的光照机制：黑暗免伤、光灵箭/光箭秒杀、手持发光方块驱逐。
 * 按需求取消飞行，作为地面生物行走。
 */
public class GhostMurasameEntity extends Monster {
    /** 亮度大于 12 时破防；因此 13 是最低可正常受伤的亮度。 */
    public static final int VULNERABLE_LIGHT_LEVEL = 13;
    /** 手持物品亮度达到 13 时触发驱逐。 */
    public static final int REPEL_ITEM_LIGHT_LEVEL = 13;
    public static final double REPEL_DISTANCE = 8.0D;

    public GhostMurasameEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RepelFromLightSourceGoal(this));
        // followingTargetEvenIfNotSeen = true：贴脸时导航到达终点不会让 goal 停摆，
        // 只要目标还活着就持续追击/攻击。
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        // 优先级 0：附近有凋绫时，锁定目标始终与凋绫保持一致（压制下面的常规索敌）。
        this.targetSelector.addGoal(0, new FollowDiaoLingTargetGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Player.class, false, target -> !RepelFromLightSourceGoal.isHoldingLightSource(target)));
    }

    /** 复用丛雨属性（40 血、8 攻击、16 跟随、2 护甲），移速单独调为 0.23。 */
    public static AttributeSupplier.Builder createAttributes() {
        return GuardianEntity.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.23D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return super.hurt(source, amount);
        }

        // 凋绫（及其投掷的丛雨之首）造成的任何伤害都完全免疫。
        if (isDiaoLingDamage(source)) {
            return false;
        }

        // 光灵箭/光箭命中时绕过亮度免疫，直接进入死亡流程。
        // 走原版 hurt→die 管线：客户端会收到受击事件（闪红/受击音效）和死亡事件（死亡音效），
        // deathTime 由原版驱动倒地动画，掉落与击杀归属也按正常死亡结算。
        if (isBanishingArrow(source)) {
            this.invulnerableTime = 0;
            return super.hurt(source, Float.MAX_VALUE);
        }

        // 黑暗中的幽灵免疫所有伤害；亮度达到 13 或自身发光时恢复正常受伤。
        if (isImmuneToDamage()) {
            return false;
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && source.getEntity() instanceof Player attacker
                && !attacker.isCreative() && !attacker.isSpectator()) {
            // 立即锁定攻击者：即使原版的复仇目标 goal 因视线/距离被 stop() 清空，也会马上重新反击。
            this.setTarget(attacker);
        }
        return damaged;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hitByPlayer) {
        super.dropCustomDeathLoot(level, source, hitByPlayer);
        // 被光灵箭（或带发光效果的箭）击败时，额外掉落 1 个丛雨的头（与丛雨同款方块）。
        if (isBanishingArrow(source)) {
            this.spawnAtLocation(new ItemStack(ModItems.headItem(MobSkullType.MURASAME).get()));
        }
    }

    public boolean isImmuneToDamage() {
        if (this.hasEffect(MobEffects.GLOWING)) {
            return false;
        }
        return this.level().getMaxLocalRawBrightness(this.blockPosition()) < VULNERABLE_LIGHT_LEVEL;
    }

    /**
     * 是否由凋绫（或其投掷物）造成的伤害。
     */
    private static boolean isDiaoLingDamage(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof DiaoLingEntity) {
            return true;
        }
        if (direct instanceof MurasameHeadProjectileEntity projectile) {
            return projectile.getOwner() instanceof DiaoLingEntity;
        }
        return source.getEntity() instanceof DiaoLingEntity;
    }

    /**
     * 识别原版光灵箭（SpectralArrow），以及带发光/光灵效果的药水箭。
     */
    public static boolean isBanishingArrow(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof SpectralArrow) {
            return true;
        }
        if (direct instanceof Arrow arrow) {
            PotionContents contents = arrow.getPickupItemStackOrigin()
                    .getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            for (MobEffectInstance effect : contents.getAllEffects()) {
                if (effect.is(MobEffects.GLOWING)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GUARDIAN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GUARDIAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GUARDIAN_DEATH.get();
    }

    @Override
    protected void playAttackSound() {
        this.playSound(ModSounds.GUARDIAN_ATTACK.get(), 1.0F, 1.0F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    /** 只检查玩家手中物品；放置的发光方块不会触发驱逐。 */
    public static final class RepelFromLightSourceGoal extends Goal {
        private static final double SCAN_DISTANCE = 16.0D;
        private final GhostMurasameEntity wraith;
        private Player threat;
        private int scanCooldown;

        private RepelFromLightSourceGoal(GhostMurasameEntity wraith) {
            this.wraith = wraith;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            // 已经在战斗（有锁定目标）时不躲光源：反击优先，避免"被反击者打两下就突然收手"。
            if (this.wraith.getTarget() != null) {
                this.threat = null;
                return false;
            }
            if (this.scanCooldown > 0) {
                --this.scanCooldown;
                return this.threat != null && this.stillThreatening();
            }
            this.scanCooldown = 10;
            this.threat = this.findNearestThreat();
            return this.threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            // 中途被攻击而获得目标时，立即让位给近战反击。
            if (this.wraith.getTarget() != null) {
                return false;
            }
            return this.threat != null && this.stillThreatening();
        }

        private boolean stillThreatening() {
            return this.threat.isAlive()
                    && isHoldingLightSource(this.threat)
                    && this.wraith.distanceToSqr(this.threat) < SCAN_DISTANCE * SCAN_DISTANCE;
        }

        private Player findNearestThreat() {
            AABB searchBox = this.wraith.getBoundingBox().inflate(SCAN_DISTANCE);
            Player nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (Player player : this.wraith.level().getEntitiesOfClass(
                    Player.class, searchBox, RepelFromLightSourceGoal::isHoldingLightSource)) {
                if (player.isSpectator() || !player.isAlive()) {
                    continue;
                }
                double distance = this.wraith.distanceToSqr(player);
                if (distance < nearestDistance && distance < SCAN_DISTANCE * SCAN_DISTANCE) {
                    nearestDistance = distance;
                    nearest = player;
                }
            }
            return nearest;
        }

        @Override
        public void tick() {
            Player player = this.threat;
            this.wraith.getLookControl().setLookAt(player);
            double distance = this.wraith.distanceTo(player);
            if (distance < REPEL_DISTANCE + 2.0D) {
                Vec3 away = this.wraith.position().subtract(player.position());
                if (away.horizontalDistanceSqr() < 1.0E-4D) {
                    away = new Vec3(1.0D, 0.0D, 0.0D);
                }
                away = away.normalize().multiply(4.0D, 0.0D, 4.0D);
                Vec3 target = this.wraith.position().add(away.x, 0.0D, away.z);
                this.wraith.getNavigation().moveTo(target.x, target.y, target.z, 1.35D);
            }
        }

        @Override
        public void stop() {
            this.threat = null;
            this.scanCooldown = 0;
            this.wraith.getNavigation().stop();
        }

        public static boolean isHoldingLightSource(LivingEntity entity) {
            return getLightLevel(entity.getMainHandItem()) >= REPEL_ITEM_LIGHT_LEVEL
                    || getLightLevel(entity.getOffhandItem()) >= REPEL_ITEM_LIGHT_LEVEL;
        }

        private static int getLightLevel(ItemStack stack) {
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
                return 0;
            }
            return blockItem.getBlock().defaultBlockState().getLightEmission();
        }
    }

    /**
     * 让幽灵丛雨的锁定目标与附近的凋绫保持一致：附近存在凋绫时本 goal 占用 TARGET 旗标，
     * 每 tick 把目标同步为凋绫当前的目标（凋绫没有目标时也一并清空），从而压制下面的常规索敌。
     */
    public static final class FollowDiaoLingTargetGoal extends Goal {
        private static final double BOSS_SEARCH_RADIUS = 32.0D;
        private static final int SCAN_INTERVAL = 10;

        private final GhostMurasameEntity wraith;
        private DiaoLingEntity boss;
        private int scanCooldown;

        FollowDiaoLingTargetGoal(GhostMurasameEntity wraith) {
            this.wraith = wraith;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (this.wraith.level().isClientSide) {
                return false;
            }
            if (this.scanCooldown > 0) {
                --this.scanCooldown;
            } else {
                this.scanCooldown = SCAN_INTERVAL;
                this.boss = this.findBoss();
            }
            return this.boss != null && this.boss.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return this.boss != null
                    && this.boss.isAlive()
                    && this.wraith.distanceToSqr(this.boss) < BOSS_SEARCH_RADIUS * BOSS_SEARCH_RADIUS;
        }

        @Override
        public void tick() {
            LivingEntity desired = this.boss.getTarget();
            if (desired != null && (!desired.isAlive() || !this.wraith.canAttack(desired))) {
                desired = null;
            }
            if (this.wraith.getTarget() != desired) {
                this.wraith.setTarget(desired);
            }
        }

        @Override
        public void stop() {
            this.boss = null;
            this.scanCooldown = 0;
        }

        private DiaoLingEntity findBoss() {
            DiaoLingEntity nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (DiaoLingEntity candidate : this.wraith.level().getEntitiesOfClass(
                    DiaoLingEntity.class, this.wraith.getBoundingBox().inflate(BOSS_SEARCH_RADIUS))) {
                double distance = this.wraith.distanceToSqr(candidate);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = candidate;
                }
            }
            return nearest;
        }
    }
}
