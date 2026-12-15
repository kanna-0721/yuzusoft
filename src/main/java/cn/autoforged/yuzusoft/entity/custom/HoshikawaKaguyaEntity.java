package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.util.FirePlacement;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 星河辉耶 —— 火属性怪物。
 *
 * 行为：
 * - 锁定目标后，周期性把目标脚下 7×7 范围铺成普通火焰；
 * - 目标较远时发射火焰弹（原版小火球），靠近后转为近战；
 * - 近战命中会把目标点燃 15 秒（与岩浆一致）。
 *
 * 属性：火焰免疫、血量 20、攻击力 6；10% 概率掉落随机耐久的火焰法杖。
 */
public class HoshikawaKaguyaEntity extends Monster {
    /** 火场铺设间隔（8 秒）/ 上限距离。 */
    private static final int AURA_INTERVAL_TICKS = 160;
    private static final double AURA_RANGE = 24.0;
    /** 近战 / 远程切换距离与冷却。 */
    private static final double MELEE_RANGE = 3.0;
    private static final double RANGED_RANGE = 24.0;
    private static final int MELEE_COOLDOWN_TICKS = 20;
    private static final int RANGED_COOLDOWN_TICKS = 40;
    /** 与岩浆相同的着火时长。 */
    private static final float LAVA_FIRE_SECONDS = 15.0F;
    private static final float FIRE_STAFF_DROP_CHANCE = 0.9F;

    private int auraCooldown;
    private int meleeCooldown;
    private int rangedCooldown;

    public HoshikawaKaguyaEntity(EntityType<? extends HoshikawaKaguyaEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, AURA_RANGE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new KaguyaAttackGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide || !this.isAlive()) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.auraCooldown = 0;
            return;
        }
        if (this.distanceToSqr(target) > AURA_RANGE * AURA_RANGE) {
            return;
        }
        if (--this.auraCooldown > 0) {
            return;
        }
        this.auraCooldown = AURA_INTERVAL_TICKS;
        FirePlacement.igniteArea(this.level(), target.blockPosition());
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.BLAZE_BURN, SoundSource.HOSTILE, 1.0F, 0.8F);
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    target.getX(), target.getY() + 0.2, target.getZ(),
                    24, 3.0, 0.2, 3.0, 0.02);
        }
    }

    /** 远近混合攻击：近距离近战，远距离发射火焰弹。 */
    private class KaguyaAttackGoal extends Goal {
        KaguyaAttackGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = HoshikawaKaguyaEntity.this.getTarget();
            return target != null && target.isAlive()
                    && HoshikawaKaguyaEntity.this.distanceToSqr(target) <= RANGED_RANGE * RANGED_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void stop() {
            HoshikawaKaguyaEntity.this.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            HoshikawaKaguyaEntity mob = HoshikawaKaguyaEntity.this;
            LivingEntity target = mob.getTarget();
            if (target == null) {
                return;
            }
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (meleeCooldown > 0) {
                meleeCooldown--;
            }
            if (rangedCooldown > 0) {
                rangedCooldown--;
            }
            double distSqr = mob.distanceToSqr(target);
            if (distSqr <= MELEE_RANGE * MELEE_RANGE) {
                mob.getNavigation().stop();
                // 贴身（≤1.5 格）时不再要求视线：站在方块边缘/火里时射线容易擦到方块，导致永远打不到
                if (meleeCooldown <= 0 && (distSqr <= 2.25 || mob.getSensing().hasLineOfSight(target))) {
                    mob.swing(InteractionHand.MAIN_HAND);
                    mob.doHurtTarget(target);
                    meleeCooldown = MELEE_COOLDOWN_TICKS;
                }
            } else {
                mob.getNavigation().moveTo(target, 1.0);
                if (rangedCooldown <= 0 && mob.getSensing().hasLineOfSight(target)) {
                    mob.shootFireballAt(target);
                    rangedCooldown = RANGED_COOLDOWN_TICKS;
                }
            }
        }
    }

    private void shootFireballAt(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 look = target.getEyePosition().subtract(this.getEyePosition()).normalize();
        SmallFireball fireball = new SmallFireball(serverLevel, this, look);
        Vec3 origin = this.getEyePosition();
        // 在视线前方生成，避免火球与自身碰撞立即消散
        fireball.setPos(origin.x + look.x * 1.0, origin.y - 0.2, origin.z + look.z * 1.0);
        serverLevel.addFreshEntity(fireball);
        this.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.0F);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) {
            living.igniteForSeconds(LAVA_FIRE_SECONDS);
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (recentlyHit && this.random.nextFloat() < FIRE_STAFF_DROP_CHANCE) {
            ItemStack staff = new ItemStack(ModItems.FIRE_STAFF.get());
            staff.setDamageValue(this.random.nextInt(staff.getMaxDamage()));
            this.spawnAtLocation(staff);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.HOSHIKAWA_KAGUYA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.HOSHIKAWA_KAGUYA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.HOSHIKAWA_KAGUYA_DEATH.get();
    }
}
