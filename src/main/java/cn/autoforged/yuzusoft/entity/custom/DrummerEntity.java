package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * 毒鼓手：友好生物（并入自 toxic_drummer 工程）。生成时手持鼓；仅在进入战斗状态（已锁定目标）后
 * 每 5 秒敲一次鼓，对 21*21*21 范围内的怪物施加 2 秒中毒；受伤时近战反击（但不反击玩家）。
 * <p>
 * 音效走 Yuzusoft 统一注册表 {@link ModSounds}，字幕键见 assets/yuzusoft/sounds.json。
 */
public class DrummerEntity extends PathfinderMob {
    /** 挥臂动画同步用的自定义实体事件 id */
    public static final byte BEAT_EVENT_ID = 52;

    /** 非召唤来源的卫哉，就近认领白雪乃爱的搜索半径（格）。 */
    private static final double LEADER_SEARCH_RADIUS = 16.0D;

    private int beatCooldown;
    private int beatAnimationTicks;

    /** 跟随对象（白雪乃爱）的 UUID，落盘保存；实体引用仅作缓存。 */
    private UUID leaderUuid;
    private Mob leaderCache;

    public DrummerEntity(EntityType<? extends DrummerEntity> type, Level level) {
        super(type, level);
        this.beatCooldown = this.random.nextInt(DrumBeats.MOB_BEAT_INTERVAL);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** 与原生被动生物一致：不会因为远离玩家被清理。 */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /** 自然生成规则：站在可生成动物的方块上，且亮度大于 8。 */
    public static boolean checkDrummerSpawnRules(EntityType<DrummerEntity> type, ServerLevelAccessor level,
                                                MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
            && level.getMaxLocalRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BeatDrumGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(4, new FollowLeaderGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new AssistLeaderGoal(this));
        this.targetSelector.addGoal(2, new RetaliateGoal(this));
    }

    /** 设置跟随对象（被香水亲吻召唤时指向白雪乃爱）。 */
    public void setLeader(Mob leader) {
        this.leaderCache = leader;
        this.leaderUuid = leader == null ? null : leader.getUUID();
    }

    /** 取回跟随对象；引用失效时按 UUID 在服务端重新解析。 */
    public Mob getLeader() {
        if (this.leaderUuid == null) {
            return null;
        }
        if (this.leaderCache != null && this.leaderCache.isAlive() && this.leaderCache.level() == this.level()) {
            return this.leaderCache;
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(this.leaderUuid);
            if (entity instanceof Mob mob && mob.isAlive()) {
                this.leaderCache = mob;
                return mob;
            }
        }
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.leaderUuid != null) {
            tag.putUUID("Leader", this.leaderUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.leaderUuid = tag.hasUUID("Leader") ? tag.getUUID("Leader") : null;
        this.leaderCache = null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        if (this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRUM.get()));
        }
        this.beatCooldown = this.random.nextInt(DrumBeats.MOB_BEAT_INTERVAL);
        // 刷怪蛋 / 自然生成 / 指令生成的卫哉没有召唤者：就近认 16 格内最近的白雪乃爱为跟随对象。
        this.tryAssignNearestLeader(level);
        return data;
    }

    private void tryAssignNearestLeader(ServerLevelAccessor level) {
        if (this.leaderUuid != null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        DualFormMobEntity nearest = null;
        double bestDistanceSqr = LEADER_SEARCH_RADIUS * LEADER_SEARCH_RADIUS;
        for (DualFormMobEntity candidate : serverLevel.getEntitiesOfClass(
                DualFormMobEntity.class,
                this.getBoundingBox().inflate(LEADER_SEARCH_RADIUS),
                DualFormMobEntity::isAlive)) {
            double distanceSqr = this.distanceToSqr(candidate);
            if (distanceSqr <= bestDistanceSqr) {
                bestDistanceSqr = distanceSqr;
                nearest = candidate;
            }
        }
        if (nearest != null) {
            this.setLeader(nearest);
        }
    }

    /** 绝不主动/被动把玩家设为目标（不反击玩家） */
    @Override
    public void setTarget(LivingEntity target) {
        if (target instanceof Player) {
            target = null;
        }
        super.setTarget(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.beatAnimationTicks > 0) {
            this.beatAnimationTicks--;
        }
        if (this.level().isClientSide || !this.isEffectiveAi()) {
            return;
        }
        if (--this.beatCooldown > 0) {
            return;
        }
        // 只在战斗状态（已锁定且存活的目标）才敲鼓攻击；平时不扫描实体、不敲鼓
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.beatCooldown = 20;
            return;
        }
        Vec3 center = this.position().add(0.0, 1.1, 0.0);
        DrumBeats.applyPoison(DrumBeats.findTargets(this.level(), center));
        this.performDrumBeat(center);
        this.beatCooldown = DrumBeats.MOB_BEAT_INTERVAL;
    }

    /** 敲鼓：挥臂 + 鼓声 + 音符环（服务端触发，粒子经 sendParticles 同步） */
    public void performDrumBeat(Vec3 center) {
        this.beatAnimationTicks = 12;
        this.swing(InteractionHand.MAIN_HAND, true);
        this.level().broadcastEntityEvent(this, BEAT_EVENT_ID);
        this.level().playSound((Player) null, this.blockPosition(),
            ModSounds.DRUM_BEAT.get(), this.getSoundSource(), 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
        DrumBeats.spawnBeatRing(this.level(), center);
    }

    /** 是否正在敲鼓动画中 */
    public boolean isBeating() {
        return this.beatAnimationTicks > 0;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BEAT_EVENT_ID) {
            if (this.level().isClientSide) {
                this.beatAnimationTicks = 12;
                this.swing(InteractionHand.MAIN_HAND, false);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** 鼓不掉落 */
    @Override
    protected float getEquipmentDropChance(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? 0.0F : super.getEquipmentDropChance(slot);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.DRUMMER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DRUMMER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DRUMMER_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 100;
    }

    /** 敲鼓瞬间原地站定（只在敲鼓动画期间占用移动/观察） */
    static class BeatDrumGoal extends Goal {
        private final DrummerEntity drummer;

        BeatDrumGoal(DrummerEntity drummer) {
            this.drummer = drummer;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.drummer.isBeating();
        }
    }

    /** 受伤反击：只反击非玩家攻击者 */
    static class RetaliateGoal extends HurtByTargetGoal {
        RetaliateGoal(DrummerEntity drummer) {
            super(drummer);
        }

        @Override
        public boolean canUse() {
            return super.canUse() && !(this.mob.getLastHurtByMob() instanceof Player);
        }
    }

    /** 跟随白雪乃爱：超过 6 格开始赶路，超过 30 格直接瞬移到她身边。 */
    static class FollowLeaderGoal extends Goal {
        private static final double START_DISTANCE_SQR = 36.0D;
        private static final double STOP_DISTANCE_SQR = 9.0D;
        private static final double TELEPORT_DISTANCE_SQR = 900.0D;

        private final DrummerEntity drummer;
        private Mob leader;
        private int recalcPathCooldown;

        FollowLeaderGoal(DrummerEntity drummer) {
            this.drummer = drummer;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Mob candidate = this.drummer.getLeader();
            if (candidate == null || candidate.level() != this.drummer.level()) {
                return false;
            }
            if (this.drummer.distanceToSqr(candidate) < START_DISTANCE_SQR) {
                return false;
            }
            this.leader = candidate;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.leader != null && this.leader.isAlive()
                && this.leader.level() == this.drummer.level()
                && this.drummer.distanceToSqr(this.leader) > STOP_DISTANCE_SQR;
        }

        @Override
        public void start() {
            this.recalcPathCooldown = 0;
        }

        @Override
        public void stop() {
            this.leader = null;
            this.drummer.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.leader == null) {
                return;
            }
            if (this.drummer.distanceToSqr(this.leader) > TELEPORT_DISTANCE_SQR) {
                double tx = this.leader.getX() + (this.drummer.getRandom().nextDouble() - 0.5D) * 2.0D;
                double tz = this.leader.getZ() + (this.drummer.getRandom().nextDouble() - 0.5D) * 2.0D;
                this.drummer.teleportTo(tx, this.leader.getY(), tz);
                this.drummer.getNavigation().stop();
                this.recalcPathCooldown = 10;
                return;
            }
            this.drummer.getLookControl().setLookAt(this.leader, 10.0F, this.drummer.getMaxHeadXRot());
            if (--this.recalcPathCooldown <= 0) {
                this.recalcPathCooldown = 10;
                this.drummer.getNavigation().moveTo(this.leader, 1.0D);
            }
        }
    }

    /** 索敌与白雪乃爱一致：同步她的当前攻击目标（玩家仍会被 {@link #setTarget} 过滤掉）。 */
    static class AssistLeaderGoal extends Goal {
        private final DrummerEntity drummer;

        AssistLeaderGoal(DrummerEntity drummer) {
            this.drummer = drummer;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Mob leader = this.drummer.getLeader();
            if (leader == null || !leader.isAlive()) {
                return false;
            }
            LivingEntity leaderTarget = leader.getTarget();
            if (leaderTarget == null || !leaderTarget.isAlive() || leaderTarget == this.drummer) {
                return false;
            }
            return this.drummer.getTarget() != leaderTarget;
        }

        @Override
        public void start() {
            Mob leader = this.drummer.getLeader();
            if (leader != null) {
                this.drummer.setTarget(leader.getTarget());
            }
        }

        @Override
        public boolean canContinueToUse() {
            Mob leader = this.drummer.getLeader();
            return leader != null && leader.isAlive()
                && this.drummer.getTarget() != null
                && this.drummer.getTarget().isAlive()
                && this.drummer.getTarget() == leader.getTarget();
        }

        @Override
        public void stop() {
            this.drummer.setTarget(null);
        }
    }
}
