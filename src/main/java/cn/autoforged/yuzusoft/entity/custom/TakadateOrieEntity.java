package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.pressure.PrimedPressureCookerEntity;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/**
 * 高楯欧丽叶 —— 会投掷高压锅的怪物。
 *
 * <p>战斗中一边缩短距离一边朝目标抛出 60 tick 后爆炸的高压锅（投掷间隔 4 秒）；
 * 贴身后改为近战（攻击力 6）。自身免疫爆炸伤害。击败固定掉落 1 个高压锅。
 */
public class TakadateOrieEntity extends Monster {
    private static final double CHASE_RANGE = 16.0;
    private static final double MELEE_RANGE = 2.4;
    private static final double THROW_RANGE = 4.0;
    private static final int MELEE_COOLDOWN_TICKS = 20;
    private static final int THROW_COOLDOWN_TICKS = 80;
    /** 投掷初速（水平方向格/tick），参考浅黄睦月的弹道参数。 */
    private static final double THROW_SPEED = 1.1;

    private int meleeCooldown;
    private int throwCooldown;

    public TakadateOrieEntity(EntityType<? extends TakadateOrieEntity> entityType, Level level) {
        super(entityType, level);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PRESSURE_COOKER.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, CHASE_RANGE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OrieAttackGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 远处抛高压锅、近处近战。 */
    private class OrieAttackGoal extends Goal {
        OrieAttackGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = TakadateOrieEntity.this.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void stop() {
            TakadateOrieEntity.this.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            TakadateOrieEntity mob = TakadateOrieEntity.this;
            LivingEntity target = mob.getTarget();
            if (target == null) {
                return;
            }
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (meleeCooldown > 0) {
                meleeCooldown--;
            }
            if (throwCooldown > 0) {
                throwCooldown--;
            }

            double distSqr = mob.distanceToSqr(target);
            if (distSqr <= MELEE_RANGE * MELEE_RANGE) {
                mob.getNavigation().stop();
                // 贴身后不再需要视线，避免站在方块边缘时射线被挡导致永远不出手
                if (meleeCooldown <= 0 && (distSqr <= 1.0 || mob.getSensing().hasLineOfSight(target))) {
                    mob.swing(InteractionHand.MAIN_HAND);
                    mob.doHurtTarget(target);
                    meleeCooldown = MELEE_COOLDOWN_TICKS;
                }
            } else {
                // 始终保持靠近；距离足够远且看得见时抛锅
                mob.getNavigation().moveTo(target, 1.0);
                if (distSqr > THROW_RANGE * THROW_RANGE && throwCooldown <= 0
                        && mob.getSensing().hasLineOfSight(target)) {
                    mob.throwPressureCooker(target);
                    throwCooldown = THROW_COOLDOWN_TICKS;
                }
            }
        }
    }

    /** 弹道瞄准：按目标脚下方块中心估算，并补偿重力。 */
    private void throwPressureCooker(LivingEntity target) {
        throwCookerAt(this.level(), this, target);
    }

    /**
     * 抛高压锅（欧丽叶本体与「欧丽叶头」融合体共用）：
     * 按目标脚下方块中心估算弹道，并补偿重力。
     */
    public static void throwCookerAt(Level level, LivingEntity thrower, LivingEntity target) {
        PrimedPressureCookerEntity cooker = new PrimedPressureCookerEntity(level,
                thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ(), thrower);
        BlockPos targetPos = target.blockPosition().below();
        double aimX = targetPos.getX() + 0.5;
        double aimY = targetPos.getY() + 1.0;
        double aimZ = targetPos.getZ() + 0.5;
        double dx = aimX - cooker.getX();
        double dy = aimY - cooker.getY();
        double dz = aimZ - cooker.getZ();
        double horizontal = Math.max(Math.sqrt(dx * dx + dz * dz), 0.001);
        double gravity = 0.04;
        double travel = Math.max(horizontal / THROW_SPEED, 0.6);
        cooker.setDeltaMovement(dx / travel, dy / travel + 0.5 * gravity * travel, dz / travel);
        cooker.setFuse(PrimedPressureCookerEntity.FUSE_TICKS);
        level.addFreshEntity(cooker);
        // 走 level.playSound：融合体已被 setSilent 静音，thrower.playSound 会被吞掉
        level.playSound(null, thrower.getX(), thrower.getY(), thrower.getZ(),
                SoundEvents.SNOWBALL_THROW, thrower.getSoundSource(), 1.0F, 0.8F);
    }

    /** 免疫爆炸伤害，避免被自己抛出的高压锅炸死。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.PRESSURE_COOKER.get()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TAKADATE_ORIE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TAKADATE_ORIE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TAKADATE_ORIE_DEATH.get();
    }
}
