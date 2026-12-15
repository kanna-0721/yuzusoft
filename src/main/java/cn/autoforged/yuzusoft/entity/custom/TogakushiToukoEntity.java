package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.api.FurnaceLitAccessor;
import cn.autoforged.yuzusoft.balance.TogakushiToukoBalance;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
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
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 户隐憧子：可驯服的人形宠物。
 * <ul>
 *   <li>面包：回血；未驯服时短暂驯服 3 分钟，倒计时结束后脱离驯服并进入 30 秒「失忆」（丢失目标、加速乱走、无法再次驯服）。</li>
 *   <li>宁宁的头 / 紬的头：永久驯服（也可把面包驯服的临时状态升级为永久）。</li>
 *   <li>驯服后：每 10 秒给主人回复 2 点饱食度（饱食度满则回饱和度，多只不叠加）；</li>
 *       让 16 格内的烟熏炉常燃。</li>
 *   <li>每 15 秒治疗 16 格内已驯服且未满血的巡 2 点血量。</li>
 *   <li>击败动物时把生肉掉落替换为熟肉（见 {@code ToukoDropEvents}）。</li>
 * </ul>
 */
public class TogakushiToukoEntity extends TamableAnimal {

    /** 褪色前的短暂驯服剩余 tick；仅服务端使用并写入 NBT。 */
    private int shortTameTicks;
    /** 是否由头颅永久驯服（永久驯服不受倒计时影响）。 */
    private boolean permanentTame;
    /** 治疗巡的倒计时。 */
    private int healMeguruTimer = TogakushiToukoBalance.HEAL_MEGURU_INTERVAL;
    /** 烟熏炉扫描倒计时。 */
    private int furnaceScanTimer;

    public TogakushiToukoEntity(EntityType<? extends TogakushiToukoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, TogakushiToukoBalance.HEALTH_WILD)
                .add(Attributes.MOVEMENT_SPEED, TogakushiToukoBalance.MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, TogakushiToukoBalance.FOLLOW_RANGE)
                .add(Attributes.ATTACK_DAMAGE, TogakushiToukoBalance.ATTACK_DAMAGE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
    }

    /** 可攻击目标：不含自己、同类、主人、以及任何已驯服的宠物。 */
    private boolean canTarget(LivingEntity candidate) {
        if (candidate == this || candidate instanceof TogakushiToukoEntity) {
            return false;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        return candidate != this.getOwner();
    }

    // ------------------------------------------------------------------
    // 状态维护
    // ------------------------------------------------------------------

    /** 失忆中：失去所有目标。 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && (this.hasEffect(ModEffects.MEMORY_LOSS) || !this.canTarget(target))) {
            target = null;
        }
        super.setTarget(target);
    }

    /** 驯服状态变化时同步血量上限：未驯服 20，驯服后 40。 */
    private void applyHealthForTameState() {
        var maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        maxHealth.setBaseValue(this.isTame()
                ? TogakushiToukoBalance.HEALTH_TAMED
                : TogakushiToukoBalance.HEALTH_WILD);
        if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
    }

    /** 短暂驯服倒计时结束：脱离驯服并进入失忆。 */
    private void enterMemoryLoss() {
        this.setTame(false, false);
        this.setOwnerUUID(null);
        this.setOrderedToSit(false);
        this.setTarget(null);
        this.getNavigation().stop();
        this.shortTameTicks = 0;
        this.permanentTame = false;
        this.addEffect(new MobEffectInstance(ModEffects.MEMORY_LOSS,
                TogakushiToukoBalance.MEMORY_LOSS_TICKS, 0, false, true), this);
        this.applyHealthForTameState();
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    12, 0.3D, 0.3D, 0.3D, 0.01D);
        }
    }

    private void tameWithBread(Player player) {
        this.tame(player);
        this.setOrderedToSit(false);
        this.setTarget(null);
        this.setPersistenceRequired();
        this.permanentTame = false;
        this.shortTameTicks = TogakushiToukoBalance.SHORT_TAME_TICKS;
        this.applyHealthForTameState();
        // 驯服后当前血量与上限一并拉满到 40。
        this.setHealth(this.getMaxHealth());
        this.level().broadcastEntityEvent(this, (byte) 7);
        this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.25F);
    }

    private void tamePermanently(Player player) {
        this.tame(player);
        this.setOrderedToSit(false);
        this.setTarget(null);
        this.setPersistenceRequired();
        this.permanentTame = true;
        this.shortTameTicks = 0;
        this.applyHealthForTameState();
        // 驯服后当前血量与上限一并拉满到 40。
        this.setHealth(this.getMaxHealth());
        this.level().broadcastEntityEvent(this, (byte) 7);
        this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.15F);
    }

    // ------------------------------------------------------------------
    // 每 tick 逻辑
    // ------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.hasEffect(ModEffects.MEMORY_LOSS) && this.getTarget() != null) {
            this.setTarget(null);
        }
        this.tickShortTame();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.tickOwnerFeed(serverLevel);
        this.tickHealMeguru(serverLevel);
        this.tickFurnaces(serverLevel);
    }

    private void tickShortTame() {
        if (!this.isTame() || this.permanentTame || this.shortTameTicks <= 0) {
            return;
        }
        if (--this.shortTameTicks <= 0) {
            this.enterMemoryLoss();
        }
    }

    /** 每 10 秒给主人回 2 点饱食度（饱食度满则回饱和度）；同一主人只由最近的一只憧子结算，避免叠加。 */
    private void tickOwnerFeed(ServerLevel level) {
        if (!this.isTame() || level.getGameTime() % TogakushiToukoBalance.OWNER_FEED_INTERVAL != 0) {
            return;
        }
        if (!(this.getOwner() instanceof Player owner) || owner.isSpectator()) {
            return;
        }
        double radiusSqr = TogakushiToukoBalance.AURA_RADIUS * TogakushiToukoBalance.AURA_RADIUS;
        if (this.distanceToSqr(owner) > radiusSqr || !this.isClosestToukoTo(owner, radiusSqr)) {
            return;
        }
        FoodData food = owner.getFoodData();
        if (food.getFoodLevel() < 20) {
            food.setFoodLevel(Math.min(20, food.getFoodLevel() + TogakushiToukoBalance.OWNER_FEED_AMOUNT));
        } else {
            food.setSaturation(Math.min(food.getFoodLevel(),
                    food.getSaturationLevel() + TogakushiToukoBalance.OWNER_FEED_AMOUNT));
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                owner.getX(), owner.getY() + owner.getBbHeight() * 0.8D, owner.getZ(),
                3, 0.25D, 0.2D, 0.25D, 0.0D);
    }

    /** 同一主人的多只憧子中，只有离主人最近的一只负责回复饱食度。 */
    private boolean isClosestToukoTo(Player owner, double radiusSqr) {
        AABB box = owner.getBoundingBox().inflate(TogakushiToukoBalance.AURA_RADIUS,
                TogakushiToukoBalance.AURA_RADIUS, TogakushiToukoBalance.AURA_RADIUS);
        List<TogakushiToukoEntity> near = this.level().getEntitiesOfClass(TogakushiToukoEntity.class, box,
                touko -> touko.isTame() && touko.isOwnedBy(owner) && touko.distanceToSqr(owner) <= radiusSqr);
        TogakushiToukoEntity closest = this;
        double best = this.distanceToSqr(owner);
        for (TogakushiToukoEntity touko : near) {
            double dist = touko.distanceToSqr(owner);
            if (dist < best || (dist == best && touko.getId() < closest.getId())) {
                best = dist;
                closest = touko;
            }
        }
        return closest == this;
    }

    /** 每 15 秒治疗 16 格内已驯服且未满血的巡（因幡巡 = FrostGuardianEntity）。 */
    private void tickHealMeguru(ServerLevel level) {
        if (--this.healMeguruTimer > 0) {
            return;
        }
        this.healMeguruTimer = TogakushiToukoBalance.HEAL_MEGURU_INTERVAL;
        double radius = TogakushiToukoBalance.AURA_RADIUS;
        AABB box = this.getBoundingBox().inflate(radius);
        boolean healed = false;
        for (FrostGuardianEntity meguru : level.getEntitiesOfClass(FrostGuardianEntity.class, box,
                guard -> guard.isTame() && guard.getHealth() < guard.getMaxHealth())) {
            if (meguru.distanceToSqr(this) > radius * radius) {
                continue;
            }
            meguru.heal(TogakushiToukoBalance.HEAL_MEGURU_AMOUNT);
            // 巡被治愈时播放她的专属语音。
            meguru.playSound(ModSounds.FROST_GUARDIAN_HEAL.get(), 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.HEART,
                    meguru.getX(), meguru.getY() + meguru.getBbHeight() * 0.9D, meguru.getZ(),
                    2, 0.2D, 0.2D, 0.2D, 0.0D);
            healed = true;
        }
        if (healed) {
            this.playSound(ModSounds.TOUKO_HEAL.get(), 1.0F, 1.0F);
        }
    }

    /** 让 16 格内的烟熏炉常燃：按区块遍历方块实体，只处理范围内的烟熏炉。 */
    private void tickFurnaces(ServerLevel level) {
        if (!this.isTame()) {
            return;
        }
        if (--this.furnaceScanTimer > 0) {
            return;
        }
        this.furnaceScanTimer = TogakushiToukoBalance.FURNACE_SCAN_INTERVAL;

        double radiusSqr = TogakushiToukoBalance.AURA_RADIUS * TogakushiToukoBalance.AURA_RADIUS;
        BlockPos center = this.blockPosition();
        int chunkRadius = (int) Math.ceil(TogakushiToukoBalance.AURA_RADIUS / 16.0D);
        int centerChunkX = this.chunkPosition().x;
        int centerChunkZ = this.chunkPosition().z;

        List<BlockPos> smokers = new ArrayList<>();
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(centerChunkX + dx, centerChunkZ + dz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof SmokerBlockEntity)) {
                        continue;
                    }
                    if (blockEntity.getBlockPos().distSqr(center) > radiusSqr) {
                        continue;
                    }
                    smokers.add(blockEntity.getBlockPos().immutable());
                }
            }
        }
        for (BlockPos pos : smokers) {
            if (level.getBlockEntity(pos) instanceof SmokerBlockEntity smoker) {
                ((FurnaceLitAccessor) smoker).yuzusoft$keepLit(TogakushiToukoBalance.FURNACE_LIT_TICKS);
            }
        }
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean headItem = isPermanentTameItem(stack);

        if (this.level().isClientSide) {
            return this.isTame() || headItem || stack.is(Items.BREAD)
                    ? InteractionResult.sidedSuccess(true)
                    : InteractionResult.PASS;
        }

        // 失忆期间无法再次驯服。
        if (this.hasEffect(ModEffects.MEMORY_LOSS)) {
            return InteractionResult.PASS;
        }

        if (headItem) {
            if (!this.isTame()) {
                consumeOne(player, stack);
                this.tamePermanently(player);
                return InteractionResult.CONSUME;
            }
            if (!this.permanentTame && this.isOwnedBy(player)) {
                consumeOne(player, stack);
                this.permanentTame = true;
                this.shortTameTicks = 0;
                this.level().broadcastEntityEvent(this, (byte) 7);
                this.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.15F);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }

        if (stack.is(Items.BREAD)) {
            if (!this.isTame()) {
                consumeOne(player, stack);
                this.tameWithBread(player);
                return InteractionResult.CONSUME;
            }
            if (this.isOwnedBy(player) && this.getHealth() < this.getMaxHealth()) {
                consumeOne(player, stack);
                this.heal(TogakushiToukoBalance.BREAD_HEAL);
                this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }

        if (this.isTame() && this.isOwnedBy(player)) {
            this.setOrderedToSit(!this.isOrderedToSit());
            this.setTarget(null);
            this.getNavigation().stop();
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    private static void consumeOne(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    /** 宁宁的头 / 紬的头：永久驯服道具。 */
    private static boolean isPermanentTameItem(ItemStack stack) {
        Item nene = ModItems.headItem(MobSkullType.NENE).get();
        Item tsumugi = ModItems.headItem(MobSkullType.SHIIBA_TSUMUGI).get();
        return stack.is(nene) || stack.is(tsumugi);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.BREAD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ------------------------------------------------------------------
    // 存档
    // ------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ToukoShortTameTicks", this.shortTameTicks);
        tag.putBoolean("ToukoPermanentTame", this.permanentTame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.shortTameTicks = tag.getInt("ToukoShortTameTicks");
        this.permanentTame = tag.getBoolean("ToukoPermanentTame");
        this.applyHealthForTameState();
    }

    // ------------------------------------------------------------------
    // 音效
    // ------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TOUKO_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TOUKO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TOUKO_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }
}
