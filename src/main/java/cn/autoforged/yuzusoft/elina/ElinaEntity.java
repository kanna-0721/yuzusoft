package cn.autoforged.yuzusoft.elina;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.util.RandomSource;

import java.util.EnumSet;

public class ElinaEntity extends PathfinderMob {
    /** 雷电释放的剩余冷却（60 tick = 3 秒） */
    private int lightningCooldown;
    /** 猜数游戏结束后的冷却截止时间（绝对 gameTime），1 局结束进入 60 秒冷却 */
    private long gameCooldownUntil = Long.MIN_VALUE;

    public ElinaEntity(EntityType<? extends ElinaEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setCustomName(Component.literal("艾莉娜"));
        this.setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        // 反击时注视攻击目标：她没有近战/远程战斗 Goal，需要单独补一个转头 Goal
        this.goalSelector.addGoal(2, new LookAtTargetGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // 被攻击后持续仇恨攻击者（创造模式玩家除外，避免创造玩家被反击）
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            protected boolean canAttack(LivingEntity target, TargetingConditions conditions) {
                if (target instanceof Player p && p.isCreative()) {
                    return false;
                }
                return super.canAttack(target, conditions);
            }
        });
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ElinaGameplay.startGame(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 免疫雷电和火焰伤害（不掉血也不触发反击）
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide()) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity living && attacker != this) {
                // 创造模式玩家不触发仇恨/反击
                if (!(living instanceof Player p) || !p.isCreative()) {
                    this.setTarget(living); // 立即建立对攻击者的持续仇恨
                    this.lightningCooldown = 0; // 让雷电立即就绪
                }
                ElinaGameplay.clearForEntity(this.getUUID()); // 中止猜数游戏
            }
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            // 对当前仇恨目标（攻击者）每 3 秒释放一次雷电（创造模式玩家除外）
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive() && !isCreativePlayer(target)) {
                if (this.lightningCooldown == 0) {
                    ElinaGameplay.retaliate((ServerLevel) this.level(), this, target);
                    this.lightningCooldown = 60;
                } else {
                    this.lightningCooldown--;
                }
            } else {
                this.lightningCooldown = 0;
            }
            if (this.tickCount % 24 == 0) {
                this.level().broadcastEntityEvent(this, (byte) 7);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.GLOW, this.getRandomX(0.55D), this.getRandomY() + 0.35D,
                        this.getRandomZ(0.55D), 0.0D, 0.04D, 0.0D);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        ElinaGameplay.clearForEntity(this.getUUID());
        super.remove(reason);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ElinaSounds.ELINA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ElinaSounds.ELINA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ElinaSounds.ELINA_DEATH.get();
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    /** 判断目标是否为创造模式玩家 */
    private static boolean isCreativePlayer(LivingEntity target) {
        return target instanceof Player p && p.isCreative();
    }

    /**
     * 有仇恨目标时持续转头看向目标。
     * <p>
     * 原版生物「看着目标」是近战/远程战斗 Goal 顺带调用 {@code getLookControl().setLookAt(...)} 实现的；
     * 艾莉娜的反击是 {@code tick()} 里直接放电，没有战斗 Goal，所以只能靠这个 Goal 补上转头。
     */
    private static class LookAtTargetGoal extends Goal {
        private final ElinaEntity mob;

        LookAtTargetGoal(ElinaEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.getTarget() != null;
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    /** 是否处于猜数结束后的冷却中 */
    public boolean isInGameCooldown() {
        return this.level() != null && this.level().getGameTime() < this.gameCooldownUntil;
    }

    /** 一局猜数结束，进入 60 秒冷却 */
    public void startGameCooldown() {
        this.gameCooldownUntil = this.level().getGameTime() + 20L * 60L;
    }

    /** 剩余冷却秒数 */
    public long getGameCooldownRemainingSeconds() {
        long remaining = this.gameCooldownUntil - this.level().getGameTime();
        return Math.max(0L, (remaining + 19L) / 20L);
    }

    public static boolean canSpawn(EntityType<ElinaEntity> type, ServerLevelAccessor level, net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos, RandomSource random) {
        return PathfinderMob.checkMobSpawnRules(type, level, reason, pos, random);
    }
}
