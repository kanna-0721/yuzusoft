package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;

/**
 * 茶园那优花（Lemonade Factory 鼓手 / 职业作曲「さゆ太」）。
 *
 * <p>友好生物：不攻击玩家，自动跟随最近的玩家。空手右键切换「攻击模式 / 音乐模式」：</p>
 * <ul>
 *     <li><b>攻击模式</b>：像宠物一样清怪——攻击攻击玩家的生物、玩家攻击的生物与攻击自己的生物；</li>
 *     <li><b>音乐模式</b>：手持任意唱片潜行右键她即可播放该唱片，播放期间 16 格内的怪物持续获得
 *     「困惑」（互相攻击、不反击攻击者），并吵醒附近已入睡的莉莉子且让她无法再入睡；
 *     唱片放完即销毁、不返还；播放期间不能切换模式，也不会因被击败而掉落唱片。</li>
 * </ul>
 * 生成时手持唱片机；玩家可用面包右键为她回复 5 点生命。
 */
public class ChazonoNayukaEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> DATA_ATTACK_MODE =
            SynchedEntityData.defineId(ChazonoNayukaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_MUSIC_PLAYING =
            SynchedEntityData.defineId(ChazonoNayukaEntity.class, EntityDataSerializers.BOOLEAN);
    /** 音乐剩余秒数（同步到客户端，用于头顶显示剩余时长）。 */
    private static final EntityDataAccessor<Integer> DATA_MUSIC_SECONDS =
            SynchedEntityData.defineId(ChazonoNayukaEntity.class, EntityDataSerializers.INT);

    /** 困惑场半径（格）。 */
    private static final double FIELD_RADIUS = 16.0D;
    private static final double FIELD_RADIUS_SQR = FIELD_RADIUS * FIELD_RADIUS;
    /** 困惑效果时长：30 秒。 */
    private static final int CONFUSION_DURATION = 600;
    /** 困惑场刷新间隔（刻）。 */
    private static final int AURA_INTERVAL = 20;
    /** 面包回血量。 */
    private static final float BREAD_HEAL = 5.0F;
    /** 跟随玩家的起始 / 停止距离。 */
    private static final float FOLLOW_START = 50.0F;
    private static final float FOLLOW_STOP = 3.0F;
    /** 协助玩家攻击的范围（格）。 */
    private static final double HELP_RANGE = 32.0D;

    /** 唱片剩余播放刻数（服务端）。 */
    private int musicTicks;
    /** 距下一次刷新困惑场的刻数（服务端）。 */
    private int auraTimer;

    public ChazonoNayukaEntity(EntityType<? extends ChazonoNayukaEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_MODE, true);
        builder.define(DATA_MUSIC_PLAYING, false);
        builder.define(DATA_MUSIC_SECONDS, 0);
    }

    // ------------------------------------------------------------------
    //  行为目标
    // ------------------------------------------------------------------

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ConditionalMeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(2, new FollowNearestPlayerGoal(this, 1.0D, FOLLOW_START, FOLLOW_STOP));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        // 与原版驯服宠物一致：先护主（谁打了玩家），再帮打（玩家在打谁），最后才是还手
        this.targetSelector.addGoal(1, new DefendPlayerTargetGoal(this));
        this.targetSelector.addGoal(2, new HelpPlayerTargetGoal(this));
        this.targetSelector.addGoal(3, new ConditionalHurtByTargetGoal(this));
    }

    /**
     * 玩家阵营（玩家本人、玩家驯服的宠物、魅惑生物）永远不进入她的攻击目标：
     * 所有目标选择器最终都会走 setTarget，这里统一过滤。
     */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && CharmHelper.isPlayerSide(target)) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    /** 近战兜底：即便目标绕过索敌，命中玩家阵营时也不结算伤害。 */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living && CharmHelper.isPlayerSide(living)) {
            return false;
        }
        return super.doHurtTarget(target);
    }

    /** 是否处于「攻击模式」且没有在放音乐。 */
    public boolean canAttack() {
        return this.isAttackMode() && !this.isMusicPlaying();
    }

    // ------------------------------------------------------------------
    //  形态与音乐
    // ------------------------------------------------------------------

    public boolean isAttackMode() {
        return Boolean.TRUE.equals(this.entityData.get(DATA_ATTACK_MODE));
    }

    public boolean isMusicPlaying() {
        return Boolean.TRUE.equals(this.entityData.get(DATA_MUSIC_PLAYING));
    }

    /** 把剩余刻数换算成秒并同步给客户端（头顶显示用）。 */
    private void updateMusicDisplay() {
        this.entityData.set(DATA_MUSIC_SECONDS, (this.musicTicks + 19) / 20);
    }

    /** 播放音乐时头顶显示「♪ 分:秒」，其余时候保持原本的名字。 */
    @Override
    public Component getName() {
        int seconds = this.entityData.get(DATA_MUSIC_SECONDS);
        if (seconds > 0) {
            return Component.literal("♪ " + String.format(java.util.Locale.ROOT, "%d:%02d",
                    seconds / 60, seconds % 60));
        }
        return super.getName();
    }

    @Override
    public boolean shouldShowName() {
        return this.entityData.get(DATA_MUSIC_SECONDS) > 0 || super.shouldShowName();
    }

    private void setAttackMode(boolean attackMode) {
        this.entityData.set(DATA_ATTACK_MODE, attackMode);
        if (!attackMode) {
            // 切到音乐模式：立刻脱战，避免音乐模式下还追着怪物打
            this.setTarget(null);
            this.getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }
        if (this.musicTicks > 0) {
            this.musicTicks--;
            if (this.musicTicks <= 0) {
                // 唱片播完：唱片已被消耗，不返还
                this.stopMusic(false);
            } else {
                // 每秒同步一次剩余时长，供头顶显示
                if (this.musicTicks % 20 == 0) {
                    this.updateMusicDisplay();
                }
                if (--this.auraTimer <= 0) {
                    this.auraTimer = AURA_INTERVAL;
                    this.refreshField();
                }
            }
        }
    }

    /**
     * 刷新困惑场：16 格内的怪物持续获得「困惑」，同时吵醒附近已入睡的莉莉子并让她们无法再入睡。
     */
    private void refreshField() {
        AABB area = this.getBoundingBox().inflate(FIELD_RADIUS);
        for (Monster monster : this.level().getEntitiesOfClass(Monster.class, area)) {
            if (!monster.isAlive() || monster.isSpectator()) {
                continue;
            }
            if (CharmHelper.isPlayerSide(monster) || this.distanceToSqr(monster) > FIELD_RADIUS_SQR) {
                continue;
            }
            monster.addEffect(new MobEffectInstance(ModEffects.CONFUSION, CONFUSION_DURATION, 0,
                    false, true, true), this);
        }
        for (SleepySpiritEntity spirit : this.level().getEntitiesOfClass(SleepySpiritEntity.class, area)) {
            if (this.distanceToSqr(spirit) > FIELD_RADIUS_SQR) {
                continue;
            }
            // wakeUp() 会把清醒冷却重置为 200 刻，睡着与快睡着的都要续期
            if (spirit.isSleeping() || spirit.getWakeCooldown() < 100) {
                spirit.wakeUp();
            }
        }
    }

    /** 播放手持唱片：读取唱片自身的曲目长度，播完即销毁。 */
    private void startMusic(Player player, ItemStack stack) {
        Optional<Holder<JukeboxSong>> holder = JukeboxSong.fromStack(this.level().registryAccess(), stack);
        if (holder.isEmpty()) {
            return;
        }
        JukeboxSong song = holder.get().value();
        this.musicTicks = song.lengthInTicks();
        this.auraTimer = AURA_INTERVAL;
        this.entityData.set(DATA_MUSIC_PLAYING, true);
        this.updateMusicDisplay();
        this.setAttackMode(false);
        this.level().playSound(null, this.blockPosition(), song.soundEvent().value(),
                SoundSource.RECORDS, 4.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.refreshField();
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.NOTE,
                    this.getX(), this.getY() + 2.0D, this.getZ(),
                    12, 0.5D, 0.4D, 0.5D, 0.0D);
        }
    }

    /** 结束播放；{@code interrupted} 为 true 时主动掐掉唱片音源（切形态 / 被击败）。 */
    private void stopMusic(boolean interrupted) {
        this.musicTicks = 0;
        this.auraTimer = 0;
        this.entityData.set(DATA_MUSIC_PLAYING, false);
        this.entityData.set(DATA_MUSIC_SECONDS, 0);
        if (!interrupted || !(this.level() instanceof ServerLevel server)) {
            return;
        }
        // RECORDS 音源只有唱片音，主动停掉避免死后音乐还在响
        ClientboundStopSoundPacket stop = new ClientboundStopSoundPacket(null, SoundSource.RECORDS);
        for (ServerPlayer player : server.players()) {
            if (player.distanceToSqr(this) <= 64.0D * 64.0D) {
                player.connection.send(stop);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        // 音乐模式中被击败：唱片随播放一起消失，不掉落
        if (this.isMusicPlaying()) {
            this.stopMusic(true);
        }
        super.die(source);
        // 死亡提示与原版驯服宠物 / 魅惑生物一致：用 CombatTracker 生成「XXX 被 YYY 杀死了」并全服广播
        if (this.level() instanceof ServerLevel server
                && server.getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES)) {
            Component message = this.getCombatTracker().getDeathMessage();
            if (message != null) {
                server.getServer().getPlayerList().broadcastSystemMessage(message, false);
            }
        }
    }

    // ------------------------------------------------------------------
    //  交互：面包回血 / 空手切换形态 / 唱片演奏
    // ------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (stack.is(Items.BREAD)) {
            return this.healWithBread(player, stack);
        }

        // 手持唱片 + 潜行右键：播放该唱片
        if (stack.has(DataComponents.JUKEBOX_PLAYABLE) && player.isShiftKeyDown()) {
            if (this.level().isClientSide()) {
                return InteractionResult.sidedSuccess(true);
            }
            if (this.isMusicPlaying()) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.chazono_nayuka.playing"), true);
                return InteractionResult.CONSUME;
            }
            if (this.isAttackMode()) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.chazono_nayuka.need_music_mode"), true);
                return InteractionResult.CONSUME;
            }
            this.startMusic(player, stack);
            return InteractionResult.CONSUME;
        }

        // 空手右键：切换 攻击模式 / 音乐模式
        if (stack.isEmpty()) {
            if (this.level().isClientSide()) {
                return InteractionResult.sidedSuccess(true);
            }
            if (this.isMusicPlaying()) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.chazono_nayuka.playing"), true);
                return InteractionResult.CONSUME;
            }
            this.setAttackMode(!this.isAttackMode());
            player.displayClientMessage(Component.translatable(this.isAttackMode()
                    ? "message.yuzusoft.chazono_nayuka.mode_attack"
                    : "message.yuzusoft.chazono_nayuka.mode_music"), true);
            return InteractionResult.CONSUME;
        }

        return super.mobInteract(player, hand);
    }

    /** 面包回血：一次 5 点，满血时不消耗。 */
    private InteractionResult healWithBread(Player player, ItemStack stack) {
        if (this.level().isClientSide()) {
            return InteractionResult.sidedSuccess(true);
        }
        float missing = this.getMaxHealth() - this.getHealth();
        if (missing <= 0.0F) {
            player.displayClientMessage(
                    Component.translatable("message.yuzusoft.chazono_nayuka.health_full"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.heal(Math.min(BREAD_HEAL, missing));
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.2D, this.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        return InteractionResult.CONSUME;
    }

    // ------------------------------------------------------------------
    //  开局手持唱片机 / 存档
    // ------------------------------------------------------------------

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        net.minecraft.world.entity.MobSpawnType spawnType,
                                        @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.JUKEBOX));
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("AttackMode", this.isAttackMode());
        compound.putInt("MusicTicks", this.musicTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setAttackMode(compound.getBoolean("AttackMode"));
        this.musicTicks = compound.getInt("MusicTicks");
        if (this.musicTicks > 0) {
            this.auraTimer = AURA_INTERVAL;
            this.entityData.set(DATA_MUSIC_PLAYING, true);
            this.updateMusicDisplay();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ------------------------------------------------------------------
    //  音效
    // ------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHAZONO_NAYUKA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHAZONO_NAYUKA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHAZONO_NAYUKA_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }

    // ------------------------------------------------------------------
    //  目标 / 移动 Goal
    // ------------------------------------------------------------------

    /** 跟随最近的玩家（攻击模式下有战斗目标时会被优先级更高的近战 Goal 抢占）。 */
    private static final class FollowNearestPlayerGoal extends Goal {
        private final ChazonoNayukaEntity mob;
        private final double speedModifier;
        private final double startDistance;
        private final double stopDistance;
        @Nullable
        private Player target;

        private FollowNearestPlayerGoal(ChazonoNayukaEntity mob, double speedModifier,
                                        float startDistance, float stopDistance) {
            this.mob = mob;
            this.speedModifier = speedModifier;
            this.startDistance = startDistance;
            this.stopDistance = stopDistance;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player nearest = this.mob.level().getNearestPlayer(this.mob, this.startDistance);
            if (nearest == null || nearest.isSpectator() || !nearest.isAlive()) {
                return false;
            }
            this.target = nearest;
            return this.mob.distanceToSqr(this.target) > this.stopDistance * this.stopDistance;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.target == null || !this.target.isAlive() || this.target.isSpectator()) {
                return false;
            }
            double distance = this.mob.distanceToSqr(this.target);
            return distance <= this.startDistance * this.startDistance
                    && distance > this.stopDistance * this.stopDistance;
        }

        @Override
        public void start() {
            this.mob.getNavigation().moveTo(this.target, this.speedModifier);
        }

        @Override
        public void stop() {
            this.target = null;
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.target != null) {
                this.mob.getNavigation().moveTo(this.target, this.speedModifier);
            }
        }
    }

    /** 只在攻击模式（且没在放音乐）下近战。 */
    private static final class ConditionalMeleeAttackGoal extends MeleeAttackGoal {
        private final ChazonoNayukaEntity mob;

        private ConditionalMeleeAttackGoal(ChazonoNayukaEntity mob, double speedModifier,
                                           boolean followEvenIfNotSeen) {
            super(mob, speedModifier, followEvenIfNotSeen);
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            return this.mob.canAttack() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.canAttack() && super.canContinueToUse();
        }
    }

    /** 「攻击自己的生物」：只在攻击模式下还手。 */
    private static final class ConditionalHurtByTargetGoal extends HurtByTargetGoal {
        private final ChazonoNayukaEntity mob;

        private ConditionalHurtByTargetGoal(ChazonoNayukaEntity mob) {
            super(mob);
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            return this.mob.canAttack() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.canAttack() && super.canContinueToUse();
        }
    }

    /**
     * 对应原版宠物的 {@code OwnerHurtByTargetGoal}：谁打了「主人」（她跟随的最近玩家），就还手打谁。
     * 因为读的是玩家的 {@code lastHurtByMob}，只有玩家真被打到之后才会触发。
     */
    private static final class DefendPlayerTargetGoal extends TargetGoal {
        private final ChazonoNayukaEntity mob;
        @Nullable
        private LivingEntity playerLastHurtBy;
        private int timestamp;

        private DefendPlayerTargetGoal(ChazonoNayukaEntity mob) {
            super(mob, false);
            this.mob = mob;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!this.mob.canAttack()) {
                return false;
            }
            Player player = this.mob.level().getNearestPlayer(this.mob, HELP_RANGE);
            if (player == null || !player.isAlive() || player.isSpectator()) {
                return false;
            }
            this.playerLastHurtBy = player.getLastHurtByMob();
            int stamp = player.getLastHurtByMobTimestamp();
            return stamp != this.timestamp
                    && this.canAttack(this.playerLastHurtBy, TargetingConditions.DEFAULT)
                    && this.isHelpfulTarget(this.playerLastHurtBy);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.playerLastHurtBy);
            Player player = this.mob.level().getNearestPlayer(this.mob, HELP_RANGE);
            if (player != null) {
                this.timestamp = player.getLastHurtByMobTimestamp();
            }
            super.start();
        }

        /** 只认怪物；玩家阵营一律不打。 */
        private boolean isHelpfulTarget(@Nullable LivingEntity candidate) {
            return candidate instanceof Monster && candidate.isAlive()
                    && !CharmHelper.isPlayerSide(candidate)
                    && this.mob.distanceToSqr(candidate) <= HELP_RANGE * HELP_RANGE;
        }
    }

    /**
     * 对应原版宠物的 {@code OwnerHurtTargetGoal}：主人正在打谁，就打谁。
     * 同样按 {@code lastHurtMobTimestamp} 去重，不会反复重锁同一个目标。
     */
    private static final class HelpPlayerTargetGoal extends TargetGoal {
        private final ChazonoNayukaEntity mob;
        @Nullable
        private LivingEntity playerLastHurt;
        private int timestamp;

        private HelpPlayerTargetGoal(ChazonoNayukaEntity mob) {
            super(mob, false);
            this.mob = mob;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!this.mob.canAttack()) {
                return false;
            }
            Player player = this.mob.level().getNearestPlayer(this.mob, HELP_RANGE);
            if (player == null || !player.isAlive() || player.isSpectator()) {
                return false;
            }
            this.playerLastHurt = player.getLastHurtMob();
            int stamp = player.getLastHurtMobTimestamp();
            return stamp != this.timestamp
                    && this.canAttack(this.playerLastHurt, TargetingConditions.DEFAULT)
                    && this.isHelpfulTarget(this.playerLastHurt);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.playerLastHurt);
            Player player = this.mob.level().getNearestPlayer(this.mob, HELP_RANGE);
            if (player != null) {
                this.timestamp = player.getLastHurtMobTimestamp();
            }
            super.start();
        }

        private boolean isHelpfulTarget(@Nullable LivingEntity candidate) {
            return candidate instanceof Monster && candidate.isAlive()
                    && !CharmHelper.isPlayerSide(candidate)
                    && this.mob.distanceToSqr(candidate) <= HELP_RANGE * HELP_RANGE;
        }
    }

    /** 守卫系（芳乃 / 丛雨 / 乃爱 / 那优花）与「顶着守卫系头颅的融合体」都是自己人，不互殴。 */
    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity) {
        return cn.autoforged.yuzusoft.entity.community.GuardianAllianceHelper.areAllied(this, entity)
                || super.isAlliedTo(entity);
    }
}
