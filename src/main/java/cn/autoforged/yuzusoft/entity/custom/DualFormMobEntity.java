package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.event.ModKeyMappings;
import cn.autoforged.yuzusoft.perfume.PerfumeKissEvents;
import cn.autoforged.yuzusoft.sound.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class DualFormMobEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_ANGRY =
            SynchedEntityData.defineId(DualFormMobEntity.class, EntityDataSerializers.BOOLEAN);
    /** 竖直输入：1=上升，-1=下降，0=无。由客户端根据空格/X 键写入并同步到服务端。 */
    private static final EntityDataAccessor<Byte> DATA_VERTICAL_INPUT =
            SynchedEntityData.defineId(DualFormMobEntity.class, EntityDataSerializers.BYTE);
    /** 低血量风暴形态：血量低于阈值时起飞并持续降雷。同步给客户端供渲染/状态判断。 */
    private static final EntityDataAccessor<Boolean> DATA_STORM_MODE =
            SynchedEntityData.defineId(DualFormMobEntity.class, EntityDataSerializers.BOOLEAN);

    /** 触发风暴形态的血量阈值（最大生命 50）。 */
    private static final float STORM_HEALTH_THRESHOLD = 20.0F;
    /** 起飞后到开始落雷前的缓冲刻数。 */
    private static final int STORM_WARMUP_TICKS = 10;
    /** 连续两次落雷的间隔（20 刻 = 1 秒）。 */
    private static final int STORM_STRIKE_INTERVAL = 20;
    /** 单次落雷对敌对生物造成的伤害。 */
    private static final float STORM_STRIKE_DAMAGE = 6.0F;
    /** 落雷波及半径（格）。 */
    private static final double STORM_STRIKE_RADIUS = 3.0D;
    /** 索敌与落雷的最大距离（格）。 */
    private static final double STORM_TARGET_RANGE = 32.0D;
    /** 起飞后相对起飞点的悬浮高度（格）。 */
    private static final double STORM_HOVER_HEIGHT = 5.0D;

    /** 开始获得抗性提升的血量上限（含）。 */
    private static final float RESISTANCE_HEALTH_THRESHOLD = 40.0F;
    /** 血量每再低多少点提升一级抗性。 */
    private static final float RESISTANCE_HEALTH_STEP = 10.0F;

    private int healTimer = 0;
    /** 风暴形态已持续刻数（服务端）。 */
    private int stormTicks;
    /** 距下次落雷的刻数（服务端）。 */
    private int strikeCooldown;
    /** 风暴形态的悬浮高度（服务端，进入时按起飞点计算）。 */
    private double stormHoverY;
    /** 缓存的最近敌对生物，避免每刻全量扫描。 */
    @Nullable
    private LivingEntity cachedStormTarget;
    /** 缓存剩余有效刻数。 */
    private int stormTargetRefresh;
    /** 风暴落雷生成的视觉闪电，退出风暴时统一清除，避免残留的天空闪烁与雷声。 */
    private final List<LightningBolt> stormBolts = new ArrayList<>();

    public DualFormMobEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 54.0)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(Attributes.ATTACK_SPEED, 1.0)
                .add(Attributes.FLYING_SPEED, 1.0)
                .add(Attributes.ARMOR, 2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANGRY, false);
        builder.define(DATA_VERTICAL_INPUT, (byte) 0);
        builder.define(DATA_STORM_MODE, false);
    }

    public boolean isStormMode() {
        return this.entityData.get(DATA_STORM_MODE);
    }

    public byte getVerticalInput() {
        return this.entityData.get(DATA_VERTICAL_INPUT);
    }

    public void setVerticalInput(byte value) {
        this.entityData.set(DATA_VERTICAL_INPUT, value);
    }

    public boolean isAngry() {
        return this.entityData.get(DATA_ANGRY);
    }

    public void setAngry(boolean angry) {
        this.entityData.set(DATA_ANGRY, angry);
        if (angry && this.isVehicle()) {
            this.ejectPassengers();
        }
    }

    /**
     * 玩家阵营（玩家本人、玩家驯服的宠物、魅惑生物）永远不进入乃爱的攻击目标。
     * 所有目标选择器最终都会走 setTarget，这里统一过滤，攻击形态下也不会误锁友军。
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


    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ConditionalMeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(2, new FollowNearestPlayerGoal(this, 1.0, 50.0f, 3.0f));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new ConditionalNearestAttackableTargetGoal(this));
        // 玩家阵营（玩家本人、玩家宠物、魅惑生物）永远不作为攻击目标
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Slime.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, MagmaCube.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Hoglin.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Zoglin.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Shulker.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Phantom.class, true,
                target -> !CharmHelper.isPlayerSide(target)));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 亲吻定身演出期间（右键香水时）不接受骑乘与形态切换，避免亲吻顺带改形态
        if (PerfumeKissEvents.isKissing(this)) {
            return InteractionResult.PASS;
        }

        if (stack.isEmpty() && player.isShiftKeyDown() && !this.isAngry() && !this.isVehicle()) {
            if (!this.level().isClientSide()) {
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        if (stack.isEmpty()) {
            if (!this.level().isClientSide()) {
                this.toggleAngryForm();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        return super.mobInteract(player, hand);
    }

    /** 切换攻击/普通形态（近距离右键与远距离交互共用）。 */
    public void toggleAngryForm() {
        this.setAngry(!this.isAngry());
        this.updateAttackAttribute();
        // 切回普通形态时立即结束风暴：不必等下一 tick 的条件判断，
        // 同时把已生成的视觉闪电和残留雷声一起清掉。
        if (!this.level().isClientSide() && !this.isAngry() && this.isStormMode()) {
            this.setStormMode(false);
        }
    }

    private void updateAttackAttribute() {
        if (this.isAngry()) {
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
        } else {
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            return;
        }

        // 目标在战斗中途变成玩家阵营（被驯服/被魅惑）时立即脱锁
        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && CharmHelper.isPlayerSide(currentTarget)) {
            this.setTarget(null);
        }

        healTimer++;
        if (healTimer >= 20) {
            healTimer = 0;
            if (this.getHealth() < this.getMaxHealth() && this.getHealth() > 0) {
                this.heal(1.0f);
            }
        }

        this.tickResistance();
        this.tickStormMode();
    }

    /**
     * 残血保护：血量 &lt;= 40 时获得抗性提升 I，血量每再低 10 点提升一级
     * （&lt;=30 为 II，&lt;=20 为 III，&lt;=10 为 IV，封顶 IV）。
     * 低于阈值期间定时刷新持续时间；回到 40 以上后让效果自然结束。
     */
    private void tickResistance() {
        float health = this.getHealth();
        if (health <= 0.0F || health > RESISTANCE_HEALTH_THRESHOLD) {
            return;
        }
        int amplifier = Mth.clamp(
                (int) ((RESISTANCE_HEALTH_THRESHOLD - health) / RESISTANCE_HEALTH_STEP), 0, 3);
        MobEffectInstance current = this.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (current == null || current.getAmplifier() != amplifier || current.getDuration() <= 20) {
            // visible=true：让药水粒子挂在她身上，玩家能直观看到当前抗性档位
            this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, amplifier, false, true, true));
        }
    }

    // ------------------------------------------------------------------
    //  低血量风暴形态：起飞 + 落雷直到血量回满
    // ------------------------------------------------------------------

    /**
     * 攻击形态下血量低于 {@link #STORM_HEALTH_THRESHOLD} 时进入风暴形态：自主起飞悬浮，
     * 每秒向敌对目标召唤一道闪电；血量回满（或因退出攻击形态/骑乘/亲吻被打断）后退出。
     * 落雷伤害只会结算到敌对生物身上，玩家、玩家宠物与魅惑生物一律排除。
     */
    private void tickStormMode() {
        boolean canStorm = this.isAngry()
                && this.getHealth() > 0.0F
                && !this.isVehicle()
                && !PerfumeKissEvents.isKissing(this);
        // 进入条件是血量低于阈值；进入后要一直维持到血量回满（50）才落地，
        // 不能只用「低于阈值」判断，否则回血到 20 的瞬间就会提前退出。
        boolean shouldStorm = canStorm
                && (this.isStormMode()
                        ? this.getHealth() < this.getMaxHealth()
                        : this.getHealth() < STORM_HEALTH_THRESHOLD);

        if (shouldStorm != this.isStormMode()) {
            this.setStormMode(shouldStorm);
        }
        if (!shouldStorm) {
            return;
        }

        this.stormTicks++;
        LivingEntity target = this.getStormTarget();
        if (target != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        if (this.stormTicks <= STORM_WARMUP_TICKS) {
            return; // 先拔高再落雷
        }
        if (--this.strikeCooldown <= 0) {
            this.strikeCooldown = STORM_STRIKE_INTERVAL;
            if (target != null) {
                this.summonLightningStrike(target);
            }
        }
    }

    private void setStormMode(boolean storm) {
        this.entityData.set(DATA_STORM_MODE, storm);
        if (this.level().isClientSide()) {
            return;
        }
        this.stormTicks = 0;
        this.strikeCooldown = 0;
        this.cachedStormTarget = null;
        this.stormTargetRefresh = 0;
        if (storm) {
            this.stormHoverY = this.getY() + STORM_HOVER_HEIGHT;
            this.getNavigation().stop();
            this.setNoGravity(true);
            if (this.level() instanceof ServerLevel level) {
                level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                        SoundSource.WEATHER, 0.6F, 1.5F);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        this.getX(), this.getY() + 1.0D, this.getZ(),
                        24, 0.5D, 0.8D, 0.5D, 0.1D);
            }
        } else {
            this.stormHoverY = this.getY();
            this.setNoGravity(false);
            this.clearStormBolts();
        }
    }

    /**
     * 清除风暴落雷残留的视觉闪电与雷声。
     * 原版 {@code LightningBolt} 即使 {@code visualOnly}，客户端仍会闪天空并播放
     * 完整长度的雷声（约 7 秒），所以退出风暴时必须主动收尾，否则切回普通形态后
     * 天空还会继续闪、雷声还在响。
     */
    private void clearStormBolts() {
        if (this.level().isClientSide()) {
            return;
        }
        for (LightningBolt bolt : this.stormBolts) {
            if (!bolt.isRemoved()) {
                bolt.discard();
            }
        }
        this.stormBolts.clear();
        // 晴天时 WEATHER 音源只有我们的雷声；主动停掉，避免雷声拖尾。
        // 下雨/雷雨时不动，否则会把雨声一起掐掉。
        if (this.level() instanceof ServerLevel level
                && !level.isRaining() && !level.isThundering()) {
            ClientboundStopSoundPacket stop =
                    new ClientboundStopSoundPacket(null, SoundSource.WEATHER);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(this) <= 64.0D * 64.0D) {
                    player.connection.send(stop);
                }
            }
        }
    }

    /** 风暴形态的悬浮移动：保持在起飞点上方，并缓慢飘向目标上空。 */
    private void stormTravel() {
        this.setNoGravity(true);

        double deltaY = Mth.clamp((this.stormHoverY - this.getY()) * 0.25D, -0.35D, 0.35D);
        double deltaX = 0.0D;
        double deltaZ = 0.0D;

        LivingEntity target = this.getStormTarget();
        if (target != null) {
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal > 6.0D) {
                double speed = Math.min(0.3D, (horizontal - 6.0D) * 0.05D);
                deltaX = dx / horizontal * speed;
                deltaZ = dz / horizontal * speed;
            }
        }

        Vec3 delta = new Vec3(deltaX, deltaY, deltaZ);
        this.setDeltaMovement(delta);
        this.move(MoverType.SELF, delta);
        this.fallDistance = 0.0F;
    }

    /** 落雷目标：当前仇恨目标 > 最近攻击她的生物 > 附近最近的敌对生物。 */
    @Nullable
    private LivingEntity getStormTarget() {
        LivingEntity target = this.getTarget();
        if (this.isStormTarget(target)) {
            return target;
        }
        LivingEntity attacker = this.getLastHurtByMob();
        if (this.isStormTarget(attacker)) {
            return attacker;
        }
        if (this.stormTargetRefresh > 0) {
            this.stormTargetRefresh--;
            if (this.isStormTarget(this.cachedStormTarget)) {
                return this.cachedStormTarget;
            }
        }
        this.cachedStormTarget = this.findNearestStormTarget();
        this.stormTargetRefresh = 10;
        return this.cachedStormTarget;
    }

    @Nullable
    private LivingEntity findNearestStormTarget() {
        if (!(this.level() instanceof ServerLevel level)) {
            return null;
        }
        LivingEntity nearest = null;
        double nearestSqr = STORM_TARGET_RANGE * STORM_TARGET_RANGE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(STORM_TARGET_RANGE), this::isStormTarget)) {
            double distanceSqr = this.distanceToSqr(candidate);
            if (distanceSqr < nearestSqr) {
                nearestSqr = distanceSqr;
                nearest = candidate;
            }
        }
        return nearest;
    }

    /** 是否可作为风暴形态的攻击目标（只打敌对生物，绝不选玩家阵营）。 */
    private boolean isStormTarget(@Nullable LivingEntity candidate) {
        if (candidate == null || candidate == this || !candidate.isAlive() || candidate.isSpectator()) {
            return false;
        }
        if (!(candidate instanceof Enemy)) {
            return false;
        }
        if (this.distanceToSqr(candidate) > STORM_TARGET_RANGE * STORM_TARGET_RANGE) {
            return false;
        }
        // 玩家本人、玩家驯服的宠物、魅惑生物永不吃落雷
        return !CharmHelper.isPlayerSide(candidate);
    }

    /** 在目标脚下召唤一道闪电；落雷本身只作为视觉表现，伤害按白名单手动结算。 */
    private void summonLightningStrike(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 strikePos = target.position();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(strikePos.x, strikePos.y, strikePos.z);
            // 只做视觉：原版闪电的范围伤害无法区分阵营，改为下方手动结算
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
            this.stormBolts.add(bolt);
            this.stormBolts.removeIf(Entity::isRemoved);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                strikePos.x, strikePos.y + 1.0D, strikePos.z,
                40, 1.2D, 1.8D, 1.2D, 0.2D);

        AABB area = new AABB(strikePos, strikePos).inflate(STORM_STRIKE_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::isStormStrikeVictim)) {
            victim.hurt(level.damageSources().lightningBolt(), STORM_STRIKE_DAMAGE);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    victim.getX(), victim.getY() + victim.getBbHeight() * 0.5D, victim.getZ(),
                    12, 0.4D, 0.6D, 0.4D, 0.1D);
        }
    }

    private boolean isStormStrikeVictim(LivingEntity candidate) {
        return candidate != this
                && candidate.isAlive()
                && candidate instanceof Enemy
                && !CharmHelper.isPlayerSide(candidate);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource damageSource) {
        return false;
    }
    private boolean wasFlying = false;

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isVehicle() && this.getControllingPassenger() instanceof Player player) {
            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(player.getXRot() * 0.5f);
            this.xRotO = this.getXRot();
            this.setYHeadRot(this.getYRot());

            float forward = player.zza;
            float strafe = player.xxa;
            float speed = 0.6f;

            // 空格上升 / 下降键下降：由客户端读真实按键写入竖直输入并同步到服务端。
            // 下降用 GLFW 物理键直读（InputConstants.isKeyDown），绕开 KeyMapping 冲突机制——
            // 环境里其他模组若默认占用同键，KeyMapping.isDown() 会被冲突检测强制为 false。
            if (this.level().isClientSide()) {
                long window = Minecraft.getInstance().getWindow().getWindow();
                int up = Minecraft.getInstance().options.keyJump.isDown() ? 1 : 0;
                InputConstants.Key descendKey = ModKeyMappings.DUALFORM_DESCEND_KEY.get().getKey();
                int down = (descendKey.getType() == InputConstants.Type.KEYSYM
                        && InputConstants.isKeyDown(window, descendKey.getValue())) ? 1 : 0;
                this.setVerticalInput((byte) (up - down));
            }
            float vertical = this.getVerticalInput() * speed;

            Vec3 movement = new Vec3(strafe * speed, vertical, forward * speed);
            movement = movement.yRot((float) Math.toRadians(-this.getYRot()));

            this.setDeltaMovement(movement);
            this.setNoGravity(true);

            this.fallDistance = 0.0f;
            player.fallDistance = 0.0f;

            this.move(MoverType.SELF, this.getDeltaMovement());

            this.fallDistance = 0.0f;
            player.fallDistance = 0.0f;
            this.wasFlying = true;

        } else if (this.isStormMode()) {
            // 低血量风暴形态：脱离地面自主悬浮，位置完全由服务端推进
            this.wasFlying = false;
            this.fallDistance = 0.0f;
            if (this.level().isClientSide()) {
                // 悬浮时仍要推进走路动画：跳过整个 travel 会让 WalkAnimationState 冻结在
                // 起飞前的 speed/position，而渲染器按 partialTick 在冻结的 speedOld/speed
                // 之间反复插值，双腿就会以 20Hz 在两帧姿态间来回跳（看起来在抽搐）。
                this.calculateEntityAnimation(false);
            } else {
                this.stormTravel();
            }

        } else {
            if (this.wasFlying) {
                this.fallDistance = 0.0f;
                this.wasFlying = false;
            }
            this.setNoGravity(false);
            super.travel(travelVector);
        }
    }


    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (!this.isAngry() && this.getFirstPassenger() instanceof Player player) {
            return player;
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof Player && !this.isAngry();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("Angry", this.isAngry());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setAngry(compound.getBoolean("Angry"));
        this.updateAttackAttribute();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.isAngry()) {
            return ModSounds.DUALFORMMOB_ANGRY.get();
        }
        return ModSounds.DUALFORMMOB_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.DUALFORMMOB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DUALFORMMOB_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }

    @Override
    public int getAmbientSoundInterval() {
        return 150;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0f;
    }

    private static class FollowNearestPlayerGoal extends Goal {
        private final DualFormMobEntity entity;
        @Nullable
        private Player target;
        private final double speedModifier;
        private final double stopDistance;
        private final double startDistance;

        public FollowNearestPlayerGoal(DualFormMobEntity entity, double speedModifier, float startDistance, float stopDistance) {
            this.entity = entity;
            this.speedModifier = speedModifier;
            this.startDistance = startDistance;
            this.stopDistance = stopDistance;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            // 攻击形态专注打怪，不跟随玩家，避免与近战目标抢控制权来回跑。
            if (this.entity.isAngry()) return false;
            Player nearest = this.entity.level().getNearestPlayer(this.entity, this.startDistance);
            if (nearest != null && !nearest.isSpectator() && nearest.isAlive()) {
                this.target = nearest;
                return this.entity.distanceToSqr(this.target) > this.stopDistance * this.stopDistance;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.entity.isAngry()) return false;
            if (this.target == null || !this.target.isAlive() || this.target.isSpectator()) return false;
            double dist = this.entity.distanceToSqr(this.target);
            return dist <= this.startDistance * this.startDistance && dist > this.stopDistance * this.stopDistance;
        }

        @Override
        public void start() {
            this.entity.getNavigation().moveTo(this.target, this.speedModifier);
        }

        @Override
        public void stop() {
            this.target = null;
            this.entity.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.target == null) return;
            this.entity.getNavigation().moveTo(this.target, this.speedModifier);
        }
    }

    private static class ConditionalMeleeAttackGoal extends MeleeAttackGoal {
        private final DualFormMobEntity entity;

        public ConditionalMeleeAttackGoal(DualFormMobEntity entity, double speedModifier, boolean followEvenIfNotSeen) {
            super(entity, speedModifier, followEvenIfNotSeen);
            this.entity = entity;
        }

        @Override
        public boolean canUse() {
            return this.entity.isAngry() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.entity.isAngry() && super.canContinueToUse();
        }
    }

    private static class ConditionalNearestAttackableTargetGoal extends NearestAttackableTargetGoal<Monster> {
        private final DualFormMobEntity entity;

        @SuppressWarnings("unchecked")
        public ConditionalNearestAttackableTargetGoal(DualFormMobEntity entity) {
            super(entity, (Class<Monster>) (Class<?>) Monster.class, 10, true, true,
                    target -> entity.isAngry() && target instanceof Monster && target.isAlive()
                            && !CharmHelper.isPlayerSide(target));
            this.entity = entity;
        }

        @Override
        public boolean canUse() {
            return this.entity.isAngry() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.entity.isAngry() && super.canContinueToUse();
        }
    }

    /** 守卫系（芳乃 / 丛雨 / 乃爱 / 那优花）与「顶着守卫系头颅的融合体」都是自己人，不互殴。 */
    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity) {
        return cn.autoforged.yuzusoft.entity.community.GuardianAllianceHelper.areAllied(this, entity)
                || super.isAlliedTo(entity);
    }
}