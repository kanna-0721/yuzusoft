package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.ai.KariyaApproachTargetGoal;
import cn.autoforged.yuzusoft.entity.ai.KariyaGuitarPickupGoal;
import cn.autoforged.yuzusoft.entity.ai.KariyaMeleeAttackGoal;
import cn.autoforged.yuzusoft.entity.ai.KariyaRangedAttackGoal;
import cn.autoforged.yuzusoft.head.MobHeadRegistry;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import cn.autoforged.yuzusoft.util.SummonPlacement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * 假屋和奏（サノバウィッチ）。
 *
 * <p>好感度 0–1200，每秒 -1；喂食可提升。行为随好感度动态变化：</p>
 * <ul>
 *     <li>好感度 &lt; 300：白天中立；夜晚（12000–24000）变为假屋黑奏，每 15 秒召唤宁宁或紬。</li>
 *     <li>好感度 300–599：归属最后喂食的玩家，参与战斗、可捡吉他远程攻击，但不跟随。</li>
 *     <li>好感度 ≥ 600：额外开启跟随。</li>
 * </ul>
 */
public class KariyaWakanaEntity extends TamableAnimal implements RangedAttackMob {

    public static final int MAX_FAVOR = 1200;
    public static final int COMBAT_THRESHOLD = 300;
    public static final int FOLLOW_THRESHOLD = 600;
    /** 吉他音波的最远射程。 */
    public static final double RANGED_RANGE = 24.0D;

    /** 好感度每 20 tick（1 秒）衰减 1 点。 */
    private static final int FAVOR_DECAY_INTERVAL = 20;
    /** 夜晚时间段。 */
    private static final long NIGHT_START = 12000L;
    private static final long NIGHT_END = 24000L;
    /** 黑奏每 15 秒尝试召唤一次。 */
    private static final int SUMMON_INTERVAL = 300;
    private static final int MAX_SUMMONS = 5;
    private static final String SUMMON_OWNER_TAG = "yuzusoft:kariya_wakana_summon";

    private static final Set<Item> RAW_MEATS = Set.of(
            Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT);
    private static final Set<Item> COOKED_MEATS = Set.of(
            Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
            Items.COOKED_MUTTON, Items.COOKED_RABBIT);

    private static final EntityDataAccessor<Boolean> DATA_NIGHT_FORM =
            SynchedEntityData.defineId(KariyaWakanaEntity.class, EntityDataSerializers.BOOLEAN);

    /** 延迟构建：实体类可能在注册表填充前被加载，不能静态取 DeferredHolder#get()。 */
    @Nullable
    private static Set<EntityType<?>> favorHeads;

    private int favor;
    private int summonTimer = SUMMON_INTERVAL;

    public KariyaWakanaEntity(EntityType<? extends KariyaWakanaEntity> type, Level level) {
        super(type, level);
        // 手里的吉他死亡必掉：1.0 的掉落率仍要求 recentlyHit，改成 guaranteed drop 才会无视伤害来源。
        this.setGuaranteedDrop(EquipmentSlot.MAINHAND);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new KariyaMeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(2, new KariyaRangedAttackGoal(this));
        this.goalSelector.addGoal(3, new KariyaApproachTargetGoal(this));
        this.goalSelector.addGoal(4, new KariyaGuitarPickupGoal(this));
        this.goalSelector.addGoal(5, new FavorFollowOwnerGoal(this, 1.15D, 10.0F, 2.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_NIGHT_FORM, false);
    }

    // ------------------------------------------------------------------
    //  好感度
    // ------------------------------------------------------------------

    public int getFavor() {
        return this.favor;
    }

    /**
     * 设置好感度并同步归属、驯服、战斗属性与夜间形态。
     *
     * @param value  目标好感度（会夹到 0–1200）
     * @param feeder 本次喂食的玩家；为 null 时（自然衰减/读档）不改变归属
     */
    public void setFavor(int value, @Nullable Player feeder) {
        int previous = this.favor;
        int clamped = Mth.clamp(value, 0, MAX_FAVOR);
        if (clamped == previous) {
            return;
        }
        this.favor = clamped;
        if (clamped >= COMBAT_THRESHOLD) {
            if (feeder != null) {
                this.setOwnerUUID(feeder.getUUID());
            }
            if (!this.isTame()) {
                this.setTame(true, false);
            }
        } else {
            // 低好感度只解除归属；不要每秒清空目标，否则挨打后 1 秒就会放弃反击。
            if (this.isTame() || this.getOwnerUUID() != null) {
                this.setTame(false, false);
                this.setOwnerUUID(null);
            }
            if (previous >= COMBAT_THRESHOLD) {
                this.setTarget(null);
            }
        }
        this.updateCombatAttributes();
        this.updateNightForm();
    }

    private void updateCombatAttributes() {
        AttributeInstance attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(this.getMeleeDamage());
        }
    }

    /** 近战攻击力：600 时为 2，此后每 100 好感 +1.5。 */
    public double getMeleeDamage() {
        int steps = Math.max(0, (this.favor - FOLLOW_THRESHOLD) / 100);
        return 2.0D + steps * 1.5D;
    }

    /** 远程攻击力：600 时为 1，此后每 100 好感 +1.2。 */
    public float getRangedDamage() {
        int steps = Math.max(0, (this.favor - FOLLOW_THRESHOLD) / 100);
        return (float) (1.0D + steps * 1.2D);
    }

    /**
     * 当前是否满足吉他远程条件：好感 ≥ 300、手持吉他、目标在射程内且有视线。
     * 不包含 4 格近战分界。
     */
    public boolean canRangedAttack(LivingEntity target) {
        if (this.favor < COMBAT_THRESHOLD || !this.isHoldingGuitar()) {
            return false;
        }
        return this.distanceToSqr(target) <= RANGED_RANGE * RANGED_RANGE
                && this.hasLineOfSight(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.tickCount % FAVOR_DECAY_INTERVAL == 0) {
            this.applyFavorDecay();
        }
        this.updateNightForm();
        if (this.isNightForm()) {
            if (--this.summonTimer <= 0) {
                this.summonTimer = SUMMON_INTERVAL;
                this.trySummon();
            }
        } else {
            this.summonTimer = SUMMON_INTERVAL;
        }
    }

    private void applyFavorDecay() {
        if (this.favor > 0) {
            this.setFavor(this.favor - 1, null);
        }
    }

    // ------------------------------------------------------------------
    //  夜间黑奏形态
    // ------------------------------------------------------------------

    public boolean isNightForm() {
        return Boolean.TRUE.equals(this.entityData.get(DATA_NIGHT_FORM));
    }

    private void updateNightForm() {
        boolean should = this.favor < COMBAT_THRESHOLD && this.isNightTime();
        if (should != this.isNightForm()) {
            this.entityData.set(DATA_NIGHT_FORM, should);
        }
    }

    private boolean isNightTime() {
        long time = this.level().getDayTime() % 24000L;
        return time >= NIGHT_START && time < NIGHT_END;
    }

    /** 每 15 秒随机召唤宁宁或紬，同一次黑奏形态最多 5 只。 */
    private void trySummon() {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        if (this.countSummons(server) >= MAX_SUMMONS) {
            return;
        }
        EntityType<?> type = this.getRandom().nextBoolean()
                ? ModEntities.DETONATOR_THROWING_MONSTER.get()
                : ModEntities.HAMMER_WIELDER.get();
        Entity summoned = type.create(server);
        if (summoned == null) {
            return;
        }
        if (!SummonPlacement.placeNear(server, this, summoned, 1.0D, 3.0D)) {
            summoned.moveTo(this.getX(), this.getY(), this.getZ(),
                    this.getRandom().nextFloat() * 360.0F, 0.0F);
        }
        summoned.getPersistentData().putUUID(SUMMON_OWNER_TAG, this.getUUID());
        server.addFreshEntity(summoned);
        server.sendParticles(ParticleTypes.SOUL,
                summoned.getX(), summoned.getY() + 1.0D, summoned.getZ(),
                12, 0.4D, 0.6D, 0.4D, 0.02D);
    }

    private int countSummons(ServerLevel server) {
        return server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(64.0D), entity -> {
            CompoundTag data = entity.getPersistentData();
            return data.hasUUID(SUMMON_OWNER_TAG)
                    && this.getUUID().equals(data.getUUID(SUMMON_OWNER_TAG));
        }).size();
    }

    @Override
    public Component getName() {
        if (this.hasCustomName()) {
            return super.getName();
        }
        return Component.translatable(this.isNightForm()
                ? "entity.yuzusoft.kariya_wakana.black"
                : "entity.yuzusoft.kariya_wakana");
    }

    // ------------------------------------------------------------------
    //  喂食与战斗
    // ------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BREAD)) {
            return this.healWithBread(player, stack);
        }
        int value = favorValue(stack);
        if (value <= 0) {
            return super.mobInteract(player, hand);
        }
        if (this.level().isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }
        if (this.favor >= MAX_FAVOR) {
            player.displayClientMessage(
                    Component.translatable("message.yuzusoft.kariya_wakana.full"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.setFavor(this.favor + value, player);
        player.displayClientMessage(Component.translatable(
                "message.yuzusoft.kariya_wakana.favor", this.favor, MAX_FAVOR), true);
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.2D, this.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        return InteractionResult.CONSUME;
    }

    /** 面包回血：一次 20 点，满血时不消耗。 */
    private InteractionResult healWithBread(Player player, ItemStack stack) {
        if (this.level().isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }
        float missing = this.getMaxHealth() - this.getHealth();
        if (missing <= 0.0F) {
            player.displayClientMessage(
                    Component.translatable("message.yuzusoft.kariya_wakana.health_full"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        float healed = Math.min(20.0F, missing);
        this.heal(healed);
        this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART,
                    this.getX(), this.getY() + 1.2D, this.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        player.displayClientMessage(Component.translatable(
                "message.yuzusoft.kariya_wakana.healed",
                (int) healed, (int) this.getHealth(), (int) this.getMaxHealth()), true);
        return InteractionResult.CONSUME;
    }

    /** 喂食表：生肉 50 / 熟肉 100 / 铁锭 50 / 金锭 100 / 钻石 300 / 七颗指定头颅 1200。 */
    private static int favorValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Items.IRON_INGOT)) {
            return 50;
        }
        if (stack.is(Items.GOLD_INGOT)) {
            return 100;
        }
        if (stack.is(Items.DIAMOND)) {
            return 300;
        }
        if (isFavorHead(stack)) {
            return MAX_FAVOR;
        }
        if (COOKED_MEATS.contains(stack.getItem())) {
            return 100;
        }
        if (RAW_MEATS.contains(stack.getItem())) {
            return 50;
        }
        return 0;
    }

    private static boolean isFavorHead(ItemStack stack) {
        EntityType<?> headType = MobHeadRegistry.entityFor(stack.getItem());
        return headType != null && favorHeads().contains(headType);
    }

    private static Set<EntityType<?>> favorHeads() {
        if (favorHeads == null) {
            favorHeads = Set.of(
                    ModEntities.DETONATOR_THROWING_MONSTER.get(), // 宁宁
                    ModEntities.FROST_GUARDIAN.get(),             // 巡
                    ModEntities.HAMMER_WIELDER.get(),             // 紬
                    ModEntities.TOGAKUSHI_TOUKO.get(),            // 憧子
                    ModEntities.GUITAR_MONSTER.get(),             // 惠凪
                    ModEntities.FLASHBANG_MONSTER.get(),          // 杏珠
                    ModEntities.SHIMAGOE_TSUKUMI.get());          // 月望
        }
        return favorHeads;
    }

    /** 主手是否拿着可远程演奏的吉他。 */
    public boolean isHoldingGuitar() {
        ItemStack stack = this.getMainHandItem();
        return stack.is(ModItems.GUITAR_WEAPON.get())
                || stack.is(ModItems.GUITAR_WEAPON_FIXED.get());
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        if (this.level().isClientSide) {
            return;
        }
        Vec3 origin = this.position().add(0.0D, this.getEyeHeight() * 0.6D, 0.0D);
        Vec3 delta = target.getEyePosition().subtract(origin);
        Vec3 dir = delta.normalize();
        if (this.level() instanceof ServerLevel server) {
            int steps = Mth.floor(delta.length()) + 7;
            for (int i = 1; i < steps; i++) {
                server.sendParticles(ParticleTypes.SONIC_BOOM,
                        origin.x + dir.x * i, origin.y + dir.y * i, origin.z + dir.z * i,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (target.hurt(this.damageSources().sonicBoom(this), this.getRangedDamage())) {
            target.push(dir.x * 0.8D, 0.3D, dir.z * 0.8D);
        }
        this.playSound(ModSounds.GUITAR_WEAPON_RANGED.get(), 2.0F, 1.0F);
        this.swing(InteractionHand.MAIN_HAND);
    }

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

    // ------------------------------------------------------------------
    //  存档与音效
    // ------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KariyaFavor", this.favor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.favor = Mth.clamp(tag.getInt("KariyaFavor"), 0, MAX_FAVOR);
        this.updateCombatAttributes();
        this.updateNightForm();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.KARIYA_WAKANA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.KARIYA_WAKANA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.KARIYA_WAKANA_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }

    /** 跟随只在好感度 ≥ 600 时生效。 */
    private static final class FavorFollowOwnerGoal extends FollowOwnerGoal {
        private final KariyaWakanaEntity wakana;

        private FavorFollowOwnerGoal(KariyaWakanaEntity wakana, double speedModifier,
                                     float startDistance, float stopDistance) {
            super(wakana, speedModifier, startDistance, stopDistance);
            this.wakana = wakana;
        }

        @Override
        public boolean canUse() {
            return this.wakana.getFavor() >= FOLLOW_THRESHOLD && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.wakana.getFavor() >= FOLLOW_THRESHOLD && super.canContinueToUse();
        }
    }
}
