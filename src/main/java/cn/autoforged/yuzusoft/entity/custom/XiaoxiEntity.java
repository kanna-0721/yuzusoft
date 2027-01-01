package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import cn.autoforged.yuzusoft.effect.FearLogic;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.ai.DanceAtJukeboxGoal;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * 小希：中立可驯服的舞者。
 * 未驯服时不主动攻击，被打会反击并发出愤怒音效；驯服后跟随主人，
 * 在旁边有正在播放的唱片机时上台跳舞，跳舞期间形成 16 格舞台光环。
 */
public class XiaoxiEntity extends TamableAnimal {
    private static final EntityDataAccessor<Boolean> DATA_DANCING =
            SynchedEntityData.defineId(XiaoxiEntity.class, EntityDataSerializers.BOOLEAN);
    /** 专属唱片是否正在播放；danceStage 只存在于服务端，动画在客户端渲染，故必须同步给客户端。 */
    private static final EntityDataAccessor<Boolean> DATA_THEME_DISC_PLAYING =
            SynchedEntityData.defineId(XiaoxiEntity.class, EntityDataSerializers.BOOLEAN);

    private int auraTimer;
    /** 正在为之起舞的唱片机位置，由 DanceAtJukeboxGoal 维护，用于判断当前播放的曲目。 */
    @Nullable
    private BlockPos danceStage;

    public XiaoxiEntity(EntityType<? extends XiaoxiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, XiaoxiBalance.XIAOXI_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, XiaoxiBalance.XIAOXI_SPEED)
                .add(Attributes.FOLLOW_RANGE, XiaoxiBalance.XIAOXI_FOLLOW_RANGE)
                .add(Attributes.ATTACK_DAMAGE, XiaoxiBalance.XIAOXI_ATTACK_DAMAGE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.35D, true));
        this.goalSelector.addGoal(3, new DanceAtJukeboxGoal(this, 1.15D));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15D, 10.0F, 2.0F));
        this.goalSelector.addGoal(5, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, XiaoxiEntity.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(XiaoxiEntity.class));
        this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DANCING, false);
        builder.define(DATA_THEME_DISC_PLAYING, false);
    }

    public boolean isDancing() {
        return Boolean.TRUE.equals(this.entityData.get(DATA_DANCING));
    }

    public void setDancing(boolean dancing) {
        if (this.isDancing() != dancing) {
            this.entityData.set(DATA_DANCING, dancing);
        }
    }

    /**
     * 专属唱片是否正在播放（已同步到客户端的标志）。
     * 客户端渲染用它决定是否播放扭腰动作；服务端每 tick 用 {@link #isThemeSongPlayingNow()} 刷新它。
     */
    public boolean isThemeDiscPlaying() {
        return Boolean.TRUE.equals(this.entityData.get(DATA_THEME_DISC_PLAYING));
    }

    private void setThemeDiscPlaying(boolean playing) {
        if (this.isThemeDiscPlaying() != playing) {
            this.entityData.set(DATA_THEME_DISC_PLAYING, playing);
        }
    }

    /** 记录/清除正在为之起舞的唱片机位置。 */
    public void setDanceStage(@Nullable BlockPos stage) {
        this.danceStage = stage;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !this.canTarget(target)) {
            target = null;
        }
        super.setTarget(target);
    }

    /** 中立伙伴不会伤害主人、同伴，也不会互相内斗；驯服后也不再攻击其它已驯服的宠物。 */
    private boolean canTarget(LivingEntity candidate) {
        if (candidate == this) {
            return false;
        }
        // 创造模式 / 旁观玩家不能被锁定（原版索敌本来也会跳过他们）
        if (candidate instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
        }
        if (candidate instanceof XiaoxiEntity) {
            return false;
        }
        // 已驯服的小希把其它驯服宠物（含主人旗下以及他人的）视为同伴，不主动/不还手攻击。
        if (this.isTame() && candidate instanceof TamableAnimal other && other.isTame()) {
            return false;
        }
        return !this.isOwnedBy(candidate);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged && amount > 0.0F && !this.level().isClientSide) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity living && this.canTarget(living)) {
                // 未驯服：挨打后锁定攻击者并持续怒吼，直到其死亡或逃出攻击范围（见 tickRage）。
                if (!this.isTame()) {
                    this.setTarget(living);
                    this.playSound(ModSounds.XIAOXI_ANGRY.get(), 1.0F, 1.05F);
                }
                this.setDancing(false);
                if (this.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                            this.getX(), this.getY() + this.getBbHeight() * 0.9D, this.getZ(),
                            3, 0.25D, 0.15D, 0.25D, 0.0D);
                }
            }
        }
        return damaged;
    }

    /** 未驯服且仍有锁定目标：处于暴怒状态，会持续怒吼。 */
    private boolean isEnraged() {
        return !this.isTame() && this.getTarget() != null;
    }

    /**
     * 暴怒维护：未驯服的希一旦挨打就锁定攻击者。每 tick 检查目标是否还活着、
     * 是否仍在攻击范围内——满足就持续怒吼并盯住目标，否则解除锁定、恢复平静。
     * 攻击范围沿用 {@link XiaoxiBalance#XIAOXI_FOLLOW_RANGE}；吼叫间隔见 {@link XiaoxiBalance#RAGE_SOUND_INTERVAL}。
     */
    private void tickRage() {
        LivingEntity target = this.getTarget();
        if (target == null || this.isTame()) {
            return;
        }
        double range = XiaoxiBalance.XIAOXI_FOLLOW_RANGE;
        if (!target.isAlive() || target.isRemoved()
                || target.level() != this.level()
                || this.distanceToSqr(target) > range * range) {
            this.setTarget(null);
            return;
        }
        // 盯住攻击者，并按固定间隔再吼一声（不每 tick 播，避免噪音过大）。
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % XiaoxiBalance.RAGE_SOUND_INTERVAL == 0) {
            this.playSound(ModSounds.XIAOXI_ANGRY.get(), 1.0F, 1.05F);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.tickRage();
        // 每 tick 刷新「专属唱片播放中」同步标志：客户端动画需据此切换扭腰动作。
        this.setThemeDiscPlaying(this.isDancing() && this.isThemeSongPlayingNow());
        if (!this.isDancing()) {
            this.auraTimer = 0;
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.tickCount % 8 == 0) {
            serverLevel.sendParticles(ParticleTypes.NOTE,
                    this.getRandomX(0.6D), this.getRandomY() + 0.4D, this.getRandomZ(0.6D),
                    1, 0.0D, 0.01D, 0.0D, 0.0D);
        }
        if (--this.auraTimer <= 0) {
            this.auraTimer = XiaoxiBalance.DANCE_AURA_INTERVAL;
            this.applyStageAura(serverLevel);
            this.applyRegenAura(serverLevel);
        }
    }

    /** 舞台光环：跳舞时给 16 格内有威胁的生物刷新 5 秒恐惧。 */
    private void applyStageAura(ServerLevel serverLevel) {
        double radius = XiaoxiBalance.DANCE_AURA_RADIUS;
        AABB box = this.getBoundingBox().inflate(radius);
        int affected = 0;
        for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, box, FearLogic::canBeScared)) {
            if (mob.distanceToSqr(this) > radius * radius) {
                continue;
            }
            boolean alreadyAfraid = mob.hasEffect(ModEffects.FEAR);
            mob.addEffect(new MobEffectInstance(ModEffects.FEAR, XiaoxiBalance.FEAR_DURATION_TICKS, 0, false, true), this);
            affected++;
            if (!alreadyAfraid) {
                serverLevel.sendParticles(ParticleTypes.SOUL,
                        mob.getX(), mob.getY() + mob.getBbHeight() * 0.7D, mob.getZ(),
                        2, 0.2D, 0.25D, 0.2D, 0.0D);
            }
        }
        // 光环真的控住怪物时，才补一声轻响，避免安静跳舞时噪音过大。
        if (affected > 0 && this.tickCount % 40 == 0) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    this.getSoundSource(), 0.5F, 1.3F);
        }
    }

    /**
     * 舞台光环的额外治疗：当正在播放小希唱片时，跳舞的小希本人与 16 格内的玩家获得生命恢复 I。
     * 只认自定义唱片，普通唱片照旧只触发恐惧光环。
     */
    private void applyRegenAura(ServerLevel serverLevel) {
        if (!this.isThemeSongPlayingNow()) {
            return;
        }
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                XiaoxiBalance.REGEN_DURATION_TICKS, 0, false, true));
        double radius = XiaoxiBalance.DANCE_AURA_RADIUS;
        AABB box = this.getBoundingBox().inflate(radius);
        for (Player player : serverLevel.getEntitiesOfClass(Player.class, box)) {
            if (player.isSpectator() || player.distanceToSqr(this) > radius * radius) {
                continue;
            }
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    XiaoxiBalance.REGEN_DURATION_TICKS, 0, false, true));
        }
    }

    /** 服务端查询：唱片机里插着小希唱片且曲目正在播放（danceStage 仅服务端有效，不可用于渲染）。 */
    private boolean isThemeSongPlayingNow() {
        if (this.danceStage == null
                || !(this.level().getBlockEntity(this.danceStage) instanceof JukeboxBlockEntity jukebox)) {
            return false;
        }
        return jukebox.getSongPlayer().isPlaying()
                && jukebox.getTheItem().is(ModItems.XIAOXI_DISC.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (!this.isTame()) {
            if (!this.isFood(itemStack)) {
                return InteractionResult.PASS;
            }
            if (this.level().isClientSide) {
                return InteractionResult.sidedSuccess(true);
            }
            this.usePlayerItem(player, hand, itemStack);
            // 粒子只能在客户端生成：必须走实体事件广播（TamableAnimal.handleEntityEvent 处理 6/7），
            // 直接调用 spawnTamingParticles 在服务端是空操作，所以之前看不到粒子。
            if (this.getRandom().nextInt(100) < XiaoxiBalance.TAMING_CHANCE) {
                this.tame(player);
                this.setPersistenceRequired();
                this.level().broadcastEntityEvent(this, (byte) 7);
                this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.25F);
            } else {
                this.level().broadcastEntityEvent(this, (byte) 6);
            }
            return InteractionResult.sidedSuccess(false);
        }

        if (!this.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        // 回血：仿照原版狼，受伤时喂食立即治疗。
        if (this.isFood(itemStack) && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide) {
                this.heal(XiaoxiBalance.BREAD_HEAL);
                this.usePlayerItem(player, hand, itemStack);
                this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        // 繁殖：满血喂食进入求爱状态，爱心粒子与配对交给原版 Animal / BreedGoal 处理。
        InteractionResult breedResult = super.mobInteract(player, hand);
        if (breedResult.consumesAction()) {
            return breedResult;
        }
        // 空手或喂食无效时，切换坐 / 站。
        if (!this.level().isClientSide) {
            this.setOrderedToSit(!this.isOrderedToSit());
            /*this.playSound(SoundEvents.CAT_PURR, 1.0F, 1.0F);*/
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.BREAD);
    }

    /** 仿照原版狼：父母已驯服时，幼年一出生就继承主人并处于驯服状态。 */
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        XiaoxiEntity child = ModEntities.XIAOXI.get().create(level);
        if (child != null && this.isTame()) {
            child.setOwnerUUID(this.getOwnerUUID());
            child.setTame(true, true);
        }
        return child;
    }

    /** 仿照原版狼：双方都已驯服、未坐下且都处于求爱状态时才能交配。 */
    @Override
    public boolean canMate(Animal otherAnimal) {
        if (otherAnimal == this || !this.isTame()) {
            return false;
        }
        if (!(otherAnimal instanceof XiaoxiEntity partner) || !partner.isTame()) {
            return false;
        }
        return !partner.isOrderedToSit() && this.isInLove() && partner.isInLove();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /*@Override
    protected void playAttackSound() {
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.55F, 1.5F);
    }*/

    @Override
    protected SoundEvent getAmbientSound() {
        // 暴怒时不再随机播空闲音，怒吼由 tickRage 按固定间隔驱动。
        return this.isEnraged() ? null : ModSounds.XIAOXI_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.XIAOXI_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.XIAOXI_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected float getSoundVolume() {
        return 1.1F;
    }

    public BlockPos stagePosition() {
        return this.blockPosition();
    }
}
