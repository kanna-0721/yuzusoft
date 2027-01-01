package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 鞍马玄十郎：小春驯服挑战的守关者。不会自然生成，只能由玩家空手右键小春时召唤。
 * <ul>
 *   <li>主动追杀玩家，近战伤害 10；</li>
 *   <li>距离合适时会跳劈（跃起后落地范围伤害）；</li>
 *   <li>目标距离超过 12 格时用气功把目标拉近；</li>
 *   <li>被击败后，与它绑定的那只小春即被驯服；不要求最后一击来自玩家，
 *       被其它生物 / 环境 / 指令杀死同样算通关，归属发起挑战的玩家；</li>
 * </ul>
 */
public class KuramaGenjuroEntity extends Monster {

    /** 挑战绑定的那只小春 UUID。 */
    @Nullable
    private UUID challengeKoharu;
    /** 发起挑战的玩家 UUID（用于提示信息）。 */
    @Nullable
    private UUID challenger;

    private int slashCooldown;
    private int pullCooldown;
    /** -1 = 没有在跳劈；>=0 = 已离地 / 正在下落。 */
    private int slashTicks = -1;
    private boolean slashAirborne;

    public KuramaGenjuroEntity(EntityType<? extends KuramaGenjuroEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ------------------------------------------------------------------
    // 挑战绑定
    // ------------------------------------------------------------------

    /** 由小春召唤时调用：记录挑战双方、锁定目标并禁止自然消失。 */
    public void beginChallenge(UUID koharuUUID, UUID challengerUUID, @Nullable Player initialTarget) {
        this.challengeKoharu = koharuUUID;
        this.challenger = challengerUUID;
        this.setPersistenceRequired();
        if (initialTarget != null) {
            this.setTarget(initialTarget);
        }
    }

    /** 创造模式 / 旁观玩家不能被锁定（原版索敌本来也会跳过他们，这里拦住 beginChallenge 的直接指定）。 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    @Nullable
    public UUID getChallengeKoharu() {
        return this.challengeKoharu;
    }

    @Nullable
    private KuramaKoharuEntity findChallengeKoharu(MinecraftServer server) {
        if (this.challengeKoharu == null) {
            return null;
        }
        for (ServerLevel serverLevel : server.getAllLevels()) {
            Entity entity = serverLevel.getEntity(this.challengeKoharu);
            if (entity instanceof KuramaKoharuEntity koharu) {
                return koharu;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 战斗：跳劈 / 气功
    // ------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.tickJumpSlash();
        this.tickQiGong();
    }

    private void tickJumpSlash() {
        if (this.slashCooldown > 0) {
            this.slashCooldown--;
        }
        if (this.slashTicks >= 0) {
            this.slashTicks++;
            if (this.slashAirborne && this.onGround() && this.slashTicks > 2) {
                this.slashAirborne = false;
                this.performSlashImpact();
                this.slashTicks = -1;
                this.slashCooldown = 100;
            } else if (this.slashTicks > 50) {
                // 掉进水里 / 被卡住时兜底，避免状态机卡死。
                this.slashTicks = -1;
                this.slashCooldown = 100;
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.slashCooldown > 0 || !this.onGround()) {
            return;
        }
        double distSqr = this.distanceToSqr(target);
        if (distSqr < 9.0D || distSqr > 144.0D || !this.getSensing().hasLineOfSight(target)) {
            return;
        }
        this.startJumpSlash(target);
    }

    private void startJumpSlash(LivingEntity target) {
        Vec3 direction = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
        if (direction.lengthSqr() < 0.01D) {
            return;
        }
        direction = direction.normalize();
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        this.getNavigation().stop();
        this.setDeltaMovement(direction.x * 0.85D, 0.55D, direction.z * 0.85D);
        this.hurtMarked = true;
        this.slashTicks = 0;
        this.slashAirborne = true;
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.75F);
    }

    private void performSlashImpact() {
        AABB box = this.getBoundingBox().inflate(2.5D, 1.5D, 2.5D);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.25F;
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (victim == this || victim instanceof KuramaGenjuroEntity || !victim.isAlive()) {
                continue;
            }
            if (victim.hurt(this.damageSources().mobAttack(this), damage)) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, 0.35D, 0.0D));
            }
        }
        this.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.3F, 0.8F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 0.2D, this.getZ(),
                    20, 1.2D, 0.3D, 1.2D, 0.2D);
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.1D, this.getZ(),
                    10, 1.0D, 0.1D, 1.0D, 0.02D);
        }
    }

    private void tickQiGong() {
        if (this.pullCooldown > 0) {
            this.pullCooldown--;
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || target.level() != this.level()) {
            return;
        }
        double distSqr = this.distanceToSqr(target);
        if (distSqr <= 12.0D * 12.0D || distSqr > 40.0D * 40.0D) {
            return;
        }
        Vec3 pull = this.position().subtract(target.position());
        double horizontal = Math.sqrt(pull.x * pull.x + pull.z * pull.z);
        if (horizontal < 0.01D) {
            return;
        }
        target.setDeltaMovement(pull.x / horizontal * 1.15D, 0.42D, pull.z / horizontal * 1.15D);
        target.hurtMarked = true;
        this.pullCooldown = 60;
        this.playSound(SoundEvents.SHULKER_SHOOT, 1.5F, 0.6F);
        if (this.level() instanceof ServerLevel serverLevel) {
            for (int i = 1; i <= 8; i++) {
                double t = i / 8.0D;
                double x = target.getX() + (this.getX() - target.getX()) * t;
                double y = target.getY() + 0.9D + (this.getY() + 1.2D - target.getY() - 0.9D) * t;
                double z = target.getZ() + (this.getZ() - target.getZ()) * t;
                serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------------
    // 死亡结算
    // ------------------------------------------------------------------

    @Override
    public void die(DamageSource cause) {
        if (!this.level().isClientSide && this.level().getServer() != null) {
            KuramaKoharuEntity koharu = this.findChallengeKoharu(this.level().getServer());
            if (koharu != null) {
                // 任何来源的死亡都算挑战通过；非玩家击杀时归发起挑战的玩家所有。
                koharu.completeChallenge(resolvePlayerKiller(cause));
            }
        }
        super.die(cause);
    }

    @Nullable
    private static Player resolvePlayerKiller(DamageSource cause) {
        if (cause.getEntity() instanceof Player player) {
            return player;
        }
        if (cause.getDirectEntity() instanceof Player player) {
            return player;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 其它
    // ------------------------------------------------------------------

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.KURAMA_GENJURO_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.KURAMA_GENJURO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.KURAMA_GENJURO_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 180;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.challengeKoharu != null) {
            tag.putUUID("KuramaChallengeKoharu", this.challengeKoharu);
        }
        if (this.challenger != null) {
            tag.putUUID("KuramaChallenger", this.challenger);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.challengeKoharu = tag.hasUUID("KuramaChallengeKoharu")
                ? tag.getUUID("KuramaChallengeKoharu") : null;
        this.challenger = tag.hasUUID("KuramaChallenger") ? tag.getUUID("KuramaChallenger") : null;
        if (this.challengeKoharu != null) {
            this.setPersistenceRequired();
        }
    }

    /** 召唤用的实体类型快捷入口（供小春调用）。 */
    public static EntityType<KuramaGenjuroEntity> type() {
        return ModEntities.KURAMA_GENJURO.get();
    }
}
