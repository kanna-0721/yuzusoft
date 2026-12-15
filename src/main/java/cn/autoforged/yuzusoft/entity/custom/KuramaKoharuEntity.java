package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import cn.autoforged.yuzusoft.util.SummonPlacement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 鞍马小春：可驯服的人形伙伴，驯服方式与众不同。
 * <ul>
 *   <li>空手右键未驯服的小春，会立刻在附近召来「鞍马玄十郎」；</li>
 *   <li>玄十郎被击败即算驯服成功（不要求补上最后一刀，非玩家击杀同样有效）；</li>
 *   <li>可驯服多只，世界也不会因为已有驯服的小春而停止自然生成；</li>
 *   <li>驯服后每 15 秒把 1 个仙贝放进主人背包，每只一生最多 16 个，背包满时等有空间再投喂；</li>
 *   <li>主人手持面包右键可给她回血（每个面包回复 8 点生命）；</li>
 *   <li>驯服后不会把玄十郎当作攻击目标。</li>
 * </ul>
 */
public class KuramaKoharuEntity extends TamableAnimal {

    /** 投喂间隔：15 秒。 */
    private static final int FEED_INTERVAL = 300;
    /** 每只驯服的小春一生最多投喂的仙贝数量。 */
    private static final int FEED_TOTAL = 16;
    /** 主人在此距离内才会投喂。 */
    private static final double FEED_RANGE = 16.0D;
    /** 一个面包回复的生命值（4 颗心）。 */
    private static final float BREAD_HEAL = 8.0F;

    private boolean challengeActive;
    @Nullable
    private UUID challengeGenjuro;
    @Nullable
    private UUID challenger;

    private int feedTimer = FEED_INTERVAL;
    private int fedTotal;
    private boolean feedFullNotified;

    public KuramaKoharuEntity(EntityType<? extends KuramaKoharuEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1D, 10.0F, 2.0F));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
    }

    // ------------------------------------------------------------------
    // 目标
    // ------------------------------------------------------------------

    private boolean canTarget(LivingEntity candidate) {
        if (candidate == this || candidate instanceof KuramaKoharuEntity) {
            return false;
        }
        if (candidate instanceof KuramaGenjuroEntity && this.isTame()) {
            return false;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        return !this.isOwnedBy(candidate);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !this.canTarget(target)) {
            target = null;
        }
        super.setTarget(target);
    }

    // ------------------------------------------------------------------
    // 每 tick
    // ------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.isTame()) {
            this.tickFeeding();
        }
    }

    /** 每 15 秒把 1 个仙贝塞进主人背包；每只一生最多 16 个，背包满时等下次再试。 */
    private void tickFeeding() {
        if (this.fedTotal >= FEED_TOTAL) {
            return;
        }
        if (!(this.getOwner() instanceof Player owner) || owner.isSpectator()
                || owner.level() != this.level()) {
            return;
        }
        if (this.distanceToSqr(owner) > FEED_RANGE * FEED_RANGE) {
            return;
        }
        if (--this.feedTimer > 0) {
            return;
        }
        this.feedTimer = FEED_INTERVAL;

        ItemStack senbei = new ItemStack(ModItems.SENBEI.get());
        if (!owner.getInventory().add(senbei)) {
            if (!this.feedFullNotified) {
                owner.displayClientMessage(
                        Component.translatable("message.yuzusoft.kurama.feed_full"), true);
                this.feedFullNotified = true;
            }
            return;
        }
        this.feedFullNotified = false;
        this.fedTotal++;
        this.playSound(SoundEvents.ITEM_PICKUP, 0.8F, 1.3F);
        owner.displayClientMessage(Component.translatable(
                "message.yuzusoft.kurama.fed", this.fedTotal, FEED_TOTAL), true);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    owner.getX(), owner.getY() + 1.2D, owner.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
    }

    // ------------------------------------------------------------------
    // 交互与驯服挑战
    // ------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BREAD)) {
            return this.healWithBread(player, stack);
        }
        if (this.level().isClientSide) {
            if (!this.isTame()) {
                return stack.isEmpty() ? InteractionResult.sidedSuccess(true) : InteractionResult.PASS;
            }
            return this.isOwnedBy(player) && stack.isEmpty()
                    ? InteractionResult.sidedSuccess(true) : InteractionResult.PASS;
        }

        if (!this.isTame()) {
            // 只接受空手右键：召来玄十郎，开始驯服挑战。
            if (!stack.isEmpty()) {
                return InteractionResult.PASS;
            }
            return this.startChallenge(player);
        }

        if (!this.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (!stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        // 空手切换坐 / 站。
        this.setOrderedToSit(!this.isOrderedToSit());
        this.setTarget(null);
        this.getNavigation().stop();
        return InteractionResult.CONSUME;
    }

    /** 面包回血：一次回复 4 点生命，满血或不是主人时不消耗面包。 */
    private InteractionResult healWithBread(Player player, ItemStack stack) {
        if (this.level().isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }
        if (!this.isTame() || !this.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        float missing = this.getMaxHealth() - this.getHealth();
        if (missing <= 0.0F) {
            player.displayClientMessage(
                    Component.translatable("message.yuzusoft.kurama.health_full"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.heal(Math.min(BREAD_HEAL, missing));
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.2D, this.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        return InteractionResult.CONSUME;
    }

    private InteractionResult startChallenge(Player player) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (this.challengeActive) {
            player.displayClientMessage(
                    Component.translatable("message.yuzusoft.kurama.challenge_pending"), true);
            return InteractionResult.CONSUME;
        }

        KuramaGenjuroEntity genjuro = ModEntities.KURAMA_GENJURO.get().create(serverLevel);
        if (genjuro == null) {
            return InteractionResult.FAIL;
        }
        if (!SummonPlacement.placeNear(serverLevel, this, genjuro, 2.0D, 5.0D)) {
            genjuro.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
        }
        genjuro.beginChallenge(this.getUUID(), player.getUUID(), player);
        serverLevel.addFreshEntity(genjuro);

        this.challengeActive = true;
        this.challengeGenjuro = genjuro.getUUID();
        this.challenger = player.getUUID();
        this.getNavigation().stop();
        this.setTarget(null);

        this.playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 0.8F);
        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                genjuro.getX(), genjuro.getY() + 1.0D, genjuro.getZ(),
                24, 0.6D, 0.8D, 0.6D, 0.02D);
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                genjuro.getX(), genjuro.getY() + 1.0D, genjuro.getZ(),
                16, 0.5D, 0.8D, 0.5D, 0.01D);
        player.displayClientMessage(
                Component.translatable("message.yuzusoft.kurama.challenge_started"), false);
        return InteractionResult.CONSUME;
    }

    /**
     * 玄十郎被击败（任何来源都算，包括其它生物 / 环境 / 指令）：真正驯服。
     * 世界里可以同时存在多只被驯服的小春。
     *
     * @param killer 击杀者，可为 {@code null}（非玩家击杀）；此时归发起挑战的玩家所有
     */
    public void completeChallenge(@Nullable Player killer) {
        if (this.isTame() || !this.challengeActive) {
            return;
        }
        UUID ownerId = this.challenger != null
                ? this.challenger
                : (killer != null ? killer.getUUID() : null);
        if (ownerId == null) {
            this.failChallenge();
            return;
        }
        Player owner = null;
        if (this.level() instanceof ServerLevel ownerLevel && ownerLevel.getServer() != null) {
            owner = ownerLevel.getServer().getPlayerList().getPlayer(ownerId);
        }

        this.challengeActive = false;
        this.challengeGenjuro = null;
        this.challenger = null;

        if (owner != null) {
            this.tame(owner);
        } else {
            // 发起挑战的玩家离线：直接按 UUID 完成驯服，等其上线后继续投喂。
            this.setTame(true, true);
            this.setOwnerUUID(ownerId);
        }
        this.setOrderedToSit(false);
        this.setTarget(null);
        this.setPersistenceRequired();
        this.setHealth(this.getMaxHealth());
        this.level().broadcastEntityEvent(this, (byte) 7);
        this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.15F);

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + this.getBbHeight() * 0.9D, this.getZ(),
                    8, 0.4D, 0.4D, 0.4D, 0.0D);
        }
        Player notify = owner != null ? owner : killer;
        if (notify != null) {
            notify.displayClientMessage(
                    Component.translatable("message.yuzusoft.kurama.tamed"), false);
        }
    }

    /** 挑战记录异常（找不到发起者 UUID）时的兜底：中断挑战，可重新右键。 */
    public void failChallenge() {
        if (this.isTame()) {
            return;
        }
        if (this.level() instanceof ServerLevel serverLevel && serverLevel.getServer() != null
                && this.challenger != null) {
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(this.challenger);
            if (player != null) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.kurama.challenge_failed"), false);
            }
        }
        this.challengeActive = false;
        this.challengeGenjuro = null;
        this.challenger = null;
    }

    /** 中止挑战：把绑定的玄十郎一并移除（用于小春死亡 / 被清除）。 */
    public void abortChallenge() {
        if (this.challengeActive && this.challengeGenjuro != null
                && this.level() instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(this.challengeGenjuro);
            if (entity instanceof KuramaGenjuroEntity genjuro) {
                genjuro.discard();
            }
        }
        this.challengeActive = false;
        this.challengeGenjuro = null;
        this.challenger = null;
    }

    // ------------------------------------------------------------------
    // 死亡结算
    // ------------------------------------------------------------------

    @Override
    public void die(DamageSource cause) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            if (!this.isTame() && this.challengeActive) {
                notifyChallenger(serverLevel, "message.yuzusoft.kurama.koharu_dead");
            }
            this.abortChallenge();
        }
        super.die(cause);
    }

    private void notifyChallenger(ServerLevel level, String key) {
        if (this.challenger == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(this.challenger);
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), false);
        }
    }

    // ------------------------------------------------------------------
    // 其它
    // ------------------------------------------------------------------

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.KURAMA_KOHARU_AMBIENT.get();
    }

    /** 空闲音间隔：比原版默认(120)拉长，避免伙伴太吵。 */
    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.KURAMA_KOHARU_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.KURAMA_KOHARU_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KuramaChallengeActive", this.challengeActive);
        if (this.challengeGenjuro != null) {
            tag.putUUID("KuramaChallengeGenjuro", this.challengeGenjuro);
        }
        if (this.challenger != null) {
            tag.putUUID("KuramaChallenger", this.challenger);
        }
        tag.putInt("KuramaFedTotal", this.fedTotal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.challengeActive = tag.getBoolean("KuramaChallengeActive");
        this.challengeGenjuro = tag.hasUUID("KuramaChallengeGenjuro")
                ? tag.getUUID("KuramaChallengeGenjuro") : null;
        this.challenger = tag.hasUUID("KuramaChallenger") ? tag.getUUID("KuramaChallenger") : null;
        this.fedTotal = tag.getInt("KuramaFedTotal");
        if (this.challengeActive || this.isTame()) {
            this.setPersistenceRequired();
        }
    }
}
